// Adapted from xodus-gaming/xodus (GPL-3.0), https://github.com/xodus-gaming/xodus/commit/a3afa0569332e32ce2677c0edc643ef85477ee3e.
use xodus::licensing::splicense::SPLicense;
use xodus::licensing::utils::{generate_string, parse_bcrypt_rsa_private};
use xodus::models::devicecredential::{Authentication, ClientInfo, DeviceAddRequest, DeviceInfo};
use xodus::models::secrets::Device;
use xodus::models::soap::BodyContent;
use xodus::tokens::TokenManager;

/// Enroll an independent device identity without requesting elevated permissions.
pub async fn ensure_credentials(
    client: &reqwest::Client,
    tokens: &TokenManager,
) -> crate::Result<()> {
    let license = match tokens.get_device_license() {
        Ok(license) => license,
        Err(_) => {
            let username = format!("02{}", generate_string(14));
            let password = generate_string(20);
            let request = DeviceAddRequest {
                client_info: ClientInfo::default(),
                authentication: Authentication::new(username.clone(), password.clone()),
                device_info: Some(DeviceInfo {
                    id: "DeviceInfo".to_string(),
                    components: provision_components(),
                    tpm_info: None,
                }),
            };
            let response = xodus::api::live::login_device_credential(client, request).await?;
            let license = Device {
                username,
                password,
                puid: response.puid,
                hwid: response.hw_device_id,
                device_id: response.license.binding.device_id.unwrap_or_default(),
                splicense: response.license.splicense_block,
            };
            tokens.save_device_license(&license)?;
            license
        }
    };
    if tokens.get_device_sts_token().is_ok() {
        return Ok(());
    }
    let license_data = SPLicense::parse_base64(&license.splicense)?;
    let signing = license_data
        .clep_sign_state
        .ok_or("Device license has no signing state")?;
    let private_key = parse_bcrypt_rsa_private(&signing.get_rsa_key())?;
    let response =
        xodus::api::live::authenticate_device(client, license.username, private_key).await?;
    let BodyContent::RequestSecurityTokenResponse(response) = response.body.body else {
        return Err("Device authentication returned no token".into());
    };
    let name = response
        .requested_security_token
        .encrypted_data
        .as_ref()
        .and_then(|data| data.key_info.key_name.as_ref())
        .ok_or("Device token has no key name")?
        .clone();
    tokens.save_device_token(name, (*response).into())?;
    Ok(())
}

#[cfg(not(target_os = "linux"))]
fn provision_components() -> Vec<xodus::models::devicecredential::Component> {
    xodus::hardware::probe_provision_components()
}

#[cfg(target_os = "linux")]
fn provision_components() -> Vec<xodus::models::devicecredential::Component> {
    use base64::{Engine, engine::general_purpose::STANDARD};
    use xodus::models::devicecredential::Component;

    // Xodus's Linux probe invokes pkexec for SMBIOS. Hardware is optional in
    // this enrollment protocol: use its existing unavailable-hardware values.
    let (challenge_v2, challenge_v4) =
        xodus::clep::challenge::get_license_challange([0; 256], [0; 64]);
    vec![
        Component::new(4113, "AA==".to_string()),
        Component::error(4101),
        Component::new(8196, STANDARD.encode(challenge_v2)),
        Component::new(8197, STANDARD.encode(challenge_v4)),
        Component::error(4100),
        Component::error(4101),
        Component::error(4102),
        Component::new(4145, "AQAAAA==".to_string()),
        Component::error(4160),
        Component::error(4161),
    ]
}

#[cfg(all(test, target_os = "linux"))]
mod tests {
    #[test]
    fn hardware_unavailability_retains_the_provisioning_challenges() {
        let components = super::provision_components();
        for id in [8196, 8197] {
            let challenge = components
                .iter()
                .find(|component| component.name == id)
                .unwrap();
            assert!(challenge.error.is_none());
            assert!(
                challenge
                    .value
                    .as_ref()
                    .is_some_and(|value| !value.is_empty())
            );
        }
        for id in [4100, 4101, 4102] {
            assert!(
                components
                    .iter()
                    .filter(|component| component.name == id)
                    .all(|component| component.error.is_some() && component.value.is_none())
            );
        }
    }
}
