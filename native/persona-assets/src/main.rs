// SPDX-License-Identifier: GPL-3.0-or-later
mod device;
mod index;
mod license;
#[cfg(feature = "interactive-login")]
mod login;
mod remote;
mod store;
#[cfg(feature = "interactive-login")]
mod webview;

use msixvc::{models::xvd::XvdHeader, xvd::XvdFile};
use msixvc_common::parse::BinaryTryParse;
use serde::Deserialize;
use sha2::{Digest, Sha256};
use std::{
    collections::BTreeMap,
    io::{self, Read},
    path::PathBuf,
    sync::Arc,
};
use tokio::io::{AsyncReadExt, AsyncSeekExt};
use xodus::tokens::{TokenManager, backend::MemoryBackend};

#[derive(Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
struct Request {
    store_auth: Option<license::StoreAuth>,
    url: String,
    header_sha256: String,
    package_version: String,
    xuid: String,
    state: PathBuf,
    output: PathBuf,
}

type Result<T> = std::result::Result<T, Box<dyn std::error::Error>>;

#[derive(Debug)]
struct InteractiveSignInRequired;

impl std::fmt::Display for InteractiveSignInRequired {
    fn fmt(&self, formatter: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        formatter.write_str("Interactive Microsoft Store sign-in is required")
    }
}

impl std::error::Error for InteractiveSignInRequired {}

#[tokio::main]
async fn main() {
    // Tokens enter only through private stdin. Receipts never include tokens or license keys.
    std::panic::set_hook(Box::new(|_| eprintln!("The package service failed")));
    match run().await {
        Ok(count) => println!("{}", serde_json::json!({"ok": true, "files": count})),
        Err(error) => {
            let response = if error.is::<InteractiveSignInRequired>() {
                serde_json::json!({"ok": false, "error": "interactive_sign_in_required"})
            } else {
                serde_json::json!({"ok": false})
            };
            println!("{response}");
            std::process::exit(1);
        }
    }
}

async fn run() -> Result<usize> {
    let mut text = String::new();
    io::stdin().take(32769).read_to_string(&mut text)?;
    if text.len() > 32768 {
        return Err("Request is too large".into());
    }
    let request: Request = serde_json::from_str(&text)?;
    acquire(request).await
}

async fn acquire(request: Request) -> Result<usize> {
    if request.xuid.is_empty() || !request.xuid.bytes().all(|b| b.is_ascii_digit()) {
        return Err("Invalid account".into());
    }
    let backend = Arc::new(store::FileBackend::new(
        request.state.clone(),
        request.xuid.clone(),
    )?);
    use fs2::FileExt;
    let lock = std::fs::OpenOptions::new()
        .create(true)
        .truncate(false)
        .read(true)
        .write(true)
        .open(request.state.join(".lock"))?;
    lock.lock_exclusive()?;
    backend.prune_expired()?;
    let tokens = TokenManager::new(backend, Arc::new(MemoryBackend::default()));
    // Browsing can request built-in assets in the background. Without interactive login,
    // report missing Store credentials before downloading metadata or enrolling a device.
    #[cfg(not(feature = "interactive-login"))]
    if tokens.get_user_sts_token().is_err() && request.store_auth.is_none() {
        return Err(InteractiveSignInRequired.into());
    }
    let client = reqwest::Client::builder()
        .redirect(reqwest::redirect::Policy::none())
        .connect_timeout(std::time::Duration::from_secs(15))
        .timeout(std::time::Duration::from_secs(60))
        .build()?;
    let mut remote = remote::Remote::new(client.clone(), &request.url).await?;
    let mut header = XvdHeader::buffer();
    remote.read_exact(&mut header).await?;
    if Sha256::digest(header)
        .iter()
        .map(|byte| format!("{byte:02x}"))
        .collect::<String>()
        != request.header_sha256
    {
        return Err("Package identity mismatch".into());
    }
    let parsed = XvdHeader::try_from_array(&header)?;
    if parsed.package_version.to_string() != request.package_version {
        return Err("Package version mismatch".into());
    }
    if let Some(auth) = &request.store_auth {
        auth.verify_account(&client, &request.xuid).await?;
    }
    device::ensure_credentials(&client, &tokens).await?;
    if tokens.get_user_sts_token().is_err() && request.store_auth.is_none() {
        #[cfg(feature = "interactive-login")]
        if login::run(&client, &tokens).await != std::process::ExitCode::SUCCESS {
            return Err("Sign-in was cancelled".into());
        }
        #[cfg(not(feature = "interactive-login"))]
        return Err(InteractiveSignInRequired.into());
    }
    remote.authenticate(&parsed).await?;
    remote.seek(std::io::SeekFrom::Start(0)).await?;
    let package = XvdFile::parse(&mut remote).await?;
    let user_files = package.parse_user_package_files(&mut remote).await?;
    let selected = if let Some(metadata) = user_files.get("SegmentMetadata.bin") {
        let files = package
            .parse_segment_metadata(&mut remote, metadata)
            .await?;
        let mut selected = BTreeMap::new();
        for (name, file) in files {
            if let Some(name) = asset_path(&name)? {
                if file.keep_encrypted {
                    return Err("Encrypted persona entry".into());
                }
                let length = file.length;
                if selected
                    .insert(
                        name,
                        index::Asset::Segments {
                            length,
                            runs: vec![file],
                        },
                    )
                    .is_some()
                {
                    return Err("Duplicate persona file".into());
                }
            }
        }
        selected
    } else {
        index::ntfs(&mut remote, &parsed, &package)?
    };
    if selected.len() > 8192
        || selected
            .values()
            .any(|file| file.length() > 32 * 1024 * 1024)
        || selected.values().map(|file| file.length()).sum::<u64>() > 256 * 1024 * 1024
    {
        return Err("Persona assets exceed the size limit".into());
    }
    if selected.is_empty() {
        return Err("Package has no persona assets".into());
    }
    let (device_key, license) = if let Some(auth) = request.store_auth {
        license::get_license_with_token(
            &client,
            &tokens,
            auth.access_token,
            auth.ticket_reference,
            package.content_id().to_string(),
            "neutral".into(),
        )
        .await?
    } else {
        let device = tokens.get_device_sts_token()?;
        let user = tokens.get_user_sts_token()?;
        let (
            xodus::models::secrets::Token::Legacy(device),
            xodus::models::secrets::Token::Legacy(user),
        ) = (device, user)
        else {
            return Err("Invalid Store credentials".into());
        };
        let xbox = xodus::api::xbox::run(&client, device, user, "http://xboxlive.com").await;
        let claims = serde_json::to_value(&xbox)?;
        if claims
            .pointer("/DisplayClaims/xui/0/xid")
            .and_then(|id| id.as_str())
            != Some(request.xuid.as_str())
        {
            tokens.remove_persistent()?;
            return Err("Sign in with the selected Bedrock account".into());
        }
        license::get_license(
            &client,
            &tokens,
            package.content_id().to_string(),
            "neutral".into(),
        )
        .await?
    };
    if license.content_keys.len() != 1 {
        return Err("Ambiguous package license".into());
    }
    let (_, content_key) = license
        .content_keys
        .into_iter()
        .next()
        .ok_or("Missing package key")?;
    let key = content_key.unpack(&device_key)?;
    drop(lock);
    std::fs::create_dir_all(&request.output)?;
    for (name, asset) in &selected {
        let output = match asset {
            index::Asset::Resident(bytes) => bytes.clone(),
            index::Asset::Segments { length, runs } => {
                let mut output = Vec::with_capacity(*length as usize);
                for file in runs {
                    let bytes = remote
                        .bytes(file.offset, file.length.div_ceil(4096) * 4096)
                        .await?;
                    for (page, content) in bytes.as_chunks::<4096>().0.iter().enumerate() {
                        remote.verify_page(file.offset + page as u64 * 4096, content)?;
                    }
                    let mut input = std::io::Cursor::new(bytes);
                    let mut content = Vec::new();
                    let padded = msixvc::xvd::SegmentFile {
                        offset: file.offset,
                        length: file.length.div_ceil(4096) * 4096,
                        data_hashs: Vec::new(),
                        keep_encrypted: false,
                    };
                    package
                        .mount_mem_fd(&mut input, &mut content, &padded, *key, |_, _| {})
                        .await?;
                    content.truncate(file.length as usize);
                    output.extend(content);
                }
                output
            }
        };
        if output.len() != asset.length() as usize {
            return Err("Asset length mismatch".into());
        }
        let path = request.output.join(name);
        std::fs::create_dir_all(path.parent().ok_or("Missing parent")?)?;
        std::fs::write(path, output)?;
    }
    Ok(selected.len())
}

const LIBRARY_DIRECTORIES: [&str; 7] = [
    "models",
    "animations",
    "animation_controllers",
    "render_controllers",
    "entity",
    "sounds",
    "particles",
];

fn library_directory(relative: &str) -> bool {
    let relative = relative.strip_prefix("__brarchive/").unwrap_or(relative);
    relative == "__brarchive"
        || relative == "textures"
        || relative.starts_with("textures/")
        || LIBRARY_DIRECTORIES.iter().any(|directory| {
            relative == *directory || relative.starts_with(&format!("{directory}/"))
        })
}

fn library_asset(relative: &str) -> bool {
    if let Some(archive) = relative.strip_prefix("__brarchive/") {
        return archive
            .strip_suffix(".brarchive")
            .is_some_and(|directory| directory != "__brarchive" && library_directory(directory));
    }
    matches!(relative, "manifest.json" | "sounds.json")
        || relative.ends_with(".json")
            && LIBRARY_DIRECTORIES
                .iter()
                .any(|directory| relative.starts_with(&format!("{directory}/")))
        || relative.starts_with("sounds/")
            && (relative.ends_with(".fsb") || relative.ends_with(".ogg"))
        || relative.starts_with("textures/")
            && (relative.ends_with(".png")
                || relative.ends_with(".jpg")
                || relative.ends_with(".tga"))
}

fn library_pack(name: &str) -> bool {
    if matches!(name, "vanilla" | "vanilla_base") {
        return true;
    }
    let Some(version) = name.strip_prefix("vanilla_") else {
        return false;
    };
    let parts: Vec<_> = version.split('.').collect();
    (2..=3).contains(&parts.len())
        && parts.iter().all(|part| {
            !part.is_empty()
                && (part.len() == 1 || !part.starts_with('0'))
                && part.bytes().all(|byte| byte.is_ascii_digit())
                && part.parse::<i32>().is_ok()
        })
}

fn asset_path(path: &str) -> Result<Option<String>> {
    let path = path.replace('\\', "/");
    let Some(path) = path.strip_prefix("data/resource_packs/") else {
        return Ok(None);
    };
    let Some((pack, relative)) = path.split_once('/') else {
        return Ok(None);
    };
    if pack != "persona" && !library_pack(pack) {
        return Ok(None);
    }
    if relative.is_empty()
        || relative.split('/').any(|part| {
            part.is_empty()
                || part == "."
                || part == ".."
                || part.contains(':')
                || part.contains('\0')
        })
    {
        return Err("Invalid persona path".into());
    }
    if pack == "persona" {
        return Ok(Some(relative.to_owned()));
    }
    if !library_asset(relative) {
        return Ok(None);
    }
    Ok(Some(format!("library/{pack}/{relative}")))
}

#[cfg(test)]
mod tests {
    use super::*;
    #[tokio::test(flavor = "multi_thread")]
    #[ignore]
    async fn official_package_index() {
        let request: Request = serde_json::from_str(
            &std::fs::read_to_string(std::env::var("STACKANVIL_PACKAGE_REQUEST").unwrap()).unwrap(),
        )
        .unwrap();
        let mut remote = remote::Remote::new(reqwest::Client::new(), &request.url)
            .await
            .unwrap();
        let mut header = XvdHeader::buffer();
        remote.read_exact(&mut header).await.unwrap();
        let header = XvdHeader::try_from_array(&header).unwrap();
        remote.authenticate(&header).await.unwrap();
        remote.seek(std::io::SeekFrom::Start(0)).await.unwrap();
        let package = XvdFile::parse(&mut remote).await.unwrap();
        let files = package.parse_user_package_files(&mut remote).await.unwrap();
        eprintln!("User package files: {:?}", files.keys().collect::<Vec<_>>());
        let files = index::ntfs(&mut remote, &header, &package).unwrap();
        let persona = files.len();
        assert!(files.contains_key("manifest.json"));
        assert!(files.contains_key("library/vanilla/__brarchive/models.brarchive"));
        assert!(files.contains_key("library/vanilla/__brarchive/models/entity.brarchive"));

        assert!(persona > 100);
        eprintln!(
            "Verified package {}, {} persona entries",
            header.package_version, persona
        );
    }
    #[tokio::test(flavor = "multi_thread")]
    #[ignore]
    async fn official_persona_assets() {
        let path = std::env::var("STACKANVIL_PACKAGE_REQUEST").unwrap();
        let mut request: Request =
            serde_json::from_str(&std::fs::read_to_string(&path).unwrap()).unwrap();
        let tokens = TokenManager::new(
            Arc::new(store::FileBackend::new(request.state.clone(), request.xuid.clone()).unwrap()),
            Arc::new(MemoryBackend::default()),
        );
        let xodus::models::secrets::Token::Legacy(device) = tokens.get_device_sts_token().unwrap()
        else {
            panic!("Missing device fixture")
        };
        let xodus::models::secrets::Token::Legacy(user) = tokens.get_user_sts_token().unwrap()
        else {
            panic!("Missing account fixture")
        };
        let response =
            xodus::api::xbox::run(&reqwest::Client::new(), device, user, "http://xboxlive.com")
                .await;
        let response = serde_json::to_value(response).unwrap();
        let xuid = response
            .pointer("/DisplayClaims/xui/0/xid")
            .unwrap()
            .as_str()
            .unwrap()
            .to_owned();
        if xuid != request.xuid {
            for key in ["user-tokens", "user-DA"] {
                std::fs::copy(
                    request.state.join(format!("{}-{key}.json", request.xuid)),
                    request.state.join(format!("{xuid}-{key}.json")),
                )
                .unwrap();
            }
            request.xuid = xuid;
        }
        let count = acquire(request).await.unwrap();
        assert!(count > 100);
        eprintln!("Acquired {count} official persona files");
    }
    #[test]
    fn selects_persona_actor_and_effect_library_files() {
        assert_eq!(
            asset_path("data\\resource_packs\\persona\\pieces\\wave.brarchive").unwrap(),
            Some("pieces/wave.brarchive".into())
        );
        for relative in [
            "models/mobs.json",
            "models/entity/zombie.v1.0.geo.json",
            "__brarchive/models.brarchive",
            "__brarchive/models/entity.brarchive",
            "animations/player.animation.json",
            "animation_controllers/player.animation_controllers.json",
            "entity/player.entity.json",
            "__brarchive/animations.brarchive",
            "__brarchive/animation_controllers.brarchive",
            "__brarchive/entity.brarchive",
            "sounds/sound_definitions.json",
            "sounds.json",
            "sounds/emote/clap.fsb",
            "sounds/emote/clap.ogg",
            "particles/basic_bubble.json",
            "__brarchive/sounds.brarchive",
            "__brarchive/particles.brarchive",
            "textures/particle/particles.png",
            "textures/particle/campfire_smoke.tga",
            "textures/flame_atlas.png",
            "textures/items/bread.png",
            "textures/items/potion_bottle_heal.png",
            "textures/entity/CaseSensitive.jpg",
            "textures/steve.png",
            "__brarchive/textures/particle.brarchive",
            "__brarchive/textures/items.brarchive",
            "__brarchive/textures/entity.brarchive",
            "__brarchive/textures.brarchive",
        ] {
            assert_eq!(
                asset_path(&format!("data/resource_packs/vanilla/{relative}")).unwrap(),
                Some(format!("library/vanilla/{relative}"))
            );
        }
        for relative in [
            "sounds/clap.exe",
            "models/clap.fsb",
            "particles/clap.ogg",
            "textures/particle/particles.json",
            "textures/flame_atlas.png.exe",
            "models/../outside.json",
        ] {
            let result = asset_path(&format!("data/resource_packs/vanilla/{relative}"));
            assert!(result.is_err() || result.unwrap().is_none());
        }
        assert!(asset_path("Minecraft.Windows.exe").unwrap().is_none());
        assert!(
            asset_path("data/resource_packs/personality/a")
                .unwrap()
                .is_none()
        );
        assert!(asset_path("data/resource_packs/persona/../secret").is_err());
    }

    #[test]
    fn selects_only_canonical_vanilla_layers() {
        for pack in [
            "vanilla",
            "vanilla_base",
            "vanilla_1.9.0",
            "vanilla_1.14",
            "vanilla_1.26.51",
        ] {
            assert!(library_pack(pack));
            for relative in [
                "manifest.json",
                "models/mobs.json",
                "render_controllers/player.render_controllers.json",
                "__brarchive/render_controllers.brarchive",
                "__brarchive/render_controllers/player.brarchive",
                "__brarchive/particles.brarchive",
            ] {
                assert_eq!(
                    asset_path(&format!("data/resource_packs/{pack}/{relative}")).unwrap(),
                    Some(format!("library/{pack}/{relative}"))
                );
            }
            assert!(
                asset_path(&format!(
                    "data/resource_packs/{pack}/models/../outside.json"
                ))
                .is_err()
            );
        }
        for pack in [
            "vanilla_music",
            "vanilla_1",
            "vanilla_1.26.51.0",
            "vanilla_01.26.51",
            "vanilla_1.26.51-beta",
            "vanilla_-1.26.51",
            "vanilla_1.26.4294967296",
            "experimental_vanilla_experiments",
            "beta",
            "platform_gdk_pc",
        ] {
            assert!(!library_pack(pack));
            assert!(
                asset_path(&format!("data/resource_packs/{pack}/models/mobs.json"))
                    .unwrap()
                    .is_none()
            );
        }
    }

    #[test]
    fn traverses_selected_library_directories_and_their_archive_parents() {
        for relative in [
            "__brarchive",
            "sounds",
            "sounds/emote",
            "particles",
            "__brarchive/sounds",
            "__brarchive/textures",
            "textures",
            "textures/particle",
            "__brarchive/textures/particle",
            "textures/items",
            "textures/entity",
            "__brarchive/textures/items",
            "__brarchive/textures/entity",
        ] {
            assert!(library_directory(relative), "{relative}");
        }
        for relative in ["soundscapes", "ui"] {
            assert!(!library_directory(relative), "{relative}");
        }
    }
}

#[cfg(all(test, not(feature = "interactive-login")))]
mod headless_tests {
    use super::*;

    #[tokio::test]
    async fn missing_store_credentials_stop_before_package_or_device_requests() {
        let root = std::env::temp_dir().join(format!("persona-headless-{}", uuid::Uuid::new_v4()));
        let request = Request {
            store_auth: None,
            url: "http://invalid.example/package".to_owned(),
            header_sha256: String::new(),
            package_version: String::new(),
            xuid: "1".to_owned(),
            state: root.join("store"),
            output: root.join("assets"),
        };
        let result = acquire(request).await;
        std::fs::remove_dir_all(root).unwrap();
        assert!(result.unwrap_err().is::<InteractiveSignInRequired>());
    }
}
