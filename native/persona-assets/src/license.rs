// Adapted from xodus-gaming/xodus (GPL-3.0), https://github.com/xodus-gaming/xodus/commit/a3afa0569332e32ce2677c0edc643ef85477ee3e.
use xodus::licensing::splicense::{DeviceKey, SPLicense};
use xodus::models::live::ExchangeUserTokenOutcome;
use xodus::models::secrets::Token;
use xodus::models::soap;
use xodus::tokens::TokenManager;

pub async fn get_license(
    client: &reqwest::Client,
    tokens: &TokenManager,
    content_id: String,
    market: String,
) -> std::result::Result<(DeviceKey, SPLicense), String> {
    let dev_token = tokens.get_device_sts_token().unwrap();
    let Token::Legacy(dev_token) = dev_token else {
        return Err("Invalid STS token".to_string());
    };
    let user = tokens.get_user().unwrap();
    let user_token = tokens.get_user_sts_token().unwrap();
    let Token::Legacy(legacy) = user_token else {
        return Err("Unspported user token".to_string());
    };

    let user_token = xodus::api::live::exchange_user_token(
        client,
        legacy,
        user.username,
        dev_token,
        None,
        Some("Silent".to_string()),
        "{d6d5a677-0872-4ab0-9442-bb792fce85c5}".to_string(),
        &[(
            "www.microsoft.com".to_owned(),
            Some(soap::PolicyReference::mbi_ssl()),
        )],
    )
    .await
    .expect("Failed to get ms user token");

    let user_token: Token = match user_token {
        ExchangeUserTokenOutcome::Fault(_) => {
            return Err("Failed to get exchange MS token".to_string());
        }
        ExchangeUserTokenOutcome::Issued(
            soap::BodyContent::RequestSecurityTokenResponseCollection(mut collection),
        ) => {
            let token = collection.security_tokens.remove(0);
            token.into()
        }
        ExchangeUserTokenOutcome::Issued(soap::BodyContent::RequestSecurityTokenResponse(
            token,
        )) => (*token).into(),
        _ => unreachable!("Only responses are handled"),
    };
    let Token::Compact(user_token) = user_token else {
        return Err("Unsupported token".to_string());
    };

    get_license_with_token(client, tokens, user_token, user.puid, content_id, market).await
}

#[derive(serde::Deserialize)]
#[serde(rename_all = "camelCase", deny_unknown_fields)]
pub struct StoreAuth {
    pub access_token: String,
    pub ticket_reference: String,
    pub xbox_ticket: String,
}

impl StoreAuth {
    pub async fn verify_account(&self, client: &reqwest::Client, xuid: &str) -> Result<(), String> {
        let user = xodus::api::xbox::authenticate_xbox_user(client, self.xbox_ticket.clone())
            .await
            .map_err(|_| "Could not verify the selected account")?;
        let xbox = xodus::api::xbox::request_xsts_token(client, user.token, "http://xboxlive.com")
            .await
            .map_err(|_| "Could not verify the selected account")?;
        let claims = serde_json::to_value(xbox).map_err(|_| "Invalid Xbox identity")?;
        if claims
            .pointer("/DisplayClaims/xui/0/xid")
            .and_then(|id| id.as_str())
            != Some(xuid)
        {
            return Err("Sign in with the selected Bedrock account".into());
        }
        Ok(())
    }
}

pub async fn get_license_with_token(
    client: &reqwest::Client,
    tokens: &TokenManager,
    user_token: String,
    ticket_reference: String,
    content_id: String,
    market: String,
) -> std::result::Result<(DeviceKey, SPLicense), String> {
    let dev_token = tokens
        .get_device_sts_token()
        .map_err(|_| "Missing device credentials")?;
    let Token::Legacy(dev_token) = dev_token else {
        return Err("Invalid device credentials".into());
    };
    let ms_device_token = xodus::api::live::exchange_device_token(
        client,
        dev_token,
        "{d6d5a677-0872-4ab0-9442-bb792fce85c5}".to_string(),
        "www.microsoft.com".to_owned(),
        Some(soap::PolicyReference::mbi_ssl()),
    )
    .await
    .map_err(|_| "Could not obtain the device licensing token")?;

    let Token::Compact(ms_device_token) = Token::from(ms_device_token) else {
        return Err("Unsupported device token".into());
    };

    let (_content, game_license) = xodus::licensing::content::get_license_content(
        client,
        ms_device_token,
        user_token,
        ticket_reference,
        content_id,
        market,
    )
    .await
    .map_err(|err| err.to_string())?;

    let game_splicense = SPLicense::parse_base64(&game_license.splicense_block)
        .expect("could not parse base64 game SPLicense");

    let dev_license = tokens.get_device_license().unwrap();
    let device_license = SPLicense::parse_base64(&dev_license.splicense)
        .expect("could not parse base64 device SPLicense");
    let key = device_license
        .encrypted_device_key
        .unwrap()
        .derive_device_key();
    Ok((key, game_splicense))
}
