use futures_util::StreamExt;
use keyring::Entry;
use reqwest::header::CONTENT_TYPE;
use serde::{Deserialize, Serialize};
use serde::de::DeserializeOwned;
use std::time::{Duration, SystemTime, UNIX_EPOCH};
use tauri::State;
use tokio::sync::Mutex;
use tokio::time::Instant;

const DEVICE_CODE_URL: &str = "https://login.microsoftonline.com/consumers/oauth2/v2.0/devicecode";
const TOKEN_URL: &str = "https://login.microsoftonline.com/consumers/oauth2/v2.0/token";
const XBOX_AUTH_URL: &str = "https://user.auth.xboxlive.com/user/authenticate";
const XSTS_AUTH_URL: &str = "https://xsts.auth.xboxlive.com/xsts/authorize";
const MINECRAFT_LOGIN_URL: &str = "https://api.minecraftservices.com/authentication/login_with_xbox";
const MINECRAFT_ENTITLEMENTS_URL: &str = "https://api.minecraftservices.com/entitlements/mcstore";
const MINECRAFT_PROFILE_URL: &str = "https://api.minecraftservices.com/minecraft/profile";
const KEYRING_SERVICE: &str = "com.obsidian.client";
const KEYRING_ACCOUNT: &str = "minecraft-session-v1";
const MAX_AUTH_RESPONSE_BYTES: usize = 1024 * 1024;

#[derive(Default)]
pub struct AuthState {
    pending: Mutex<Option<PendingLogin>>,
}

struct PendingLogin {
    client_id: String,
    device_code: String,
    expires_at: Instant,
    poll_interval: Duration,
    next_poll_at: Instant,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct DeviceLoginPrompt {
    pub verification_uri: String,
    pub user_code: String,
    pub expires_in_seconds: u64,
    pub interval_seconds: u64,
}

#[derive(Clone, Deserialize, Serialize)]
#[serde(rename_all = "camelCase")]
pub struct AccountSummary {
    pub username: String,
    pub uuid: String,
    pub expires_at_unix: u64,
}

#[derive(Deserialize)]
#[serde(rename_all = "snake_case")]
struct DeviceCodeResponse {
    device_code: String,
    user_code: String,
    verification_uri: String,
    expires_in: u64,
    interval: Option<u64>,
}

#[derive(Deserialize)]
struct OAuthError {
    error: String,
}

#[derive(Deserialize)]
#[serde(rename_all = "snake_case")]
struct MicrosoftTokenResponse {
    access_token: String,
    refresh_token: Option<String>,
}

#[derive(Serialize)]
struct XboxProperties {
    #[serde(rename = "AuthMethod")]
    auth_method: &'static str,
    #[serde(rename = "SiteName")]
    site_name: &'static str,
    #[serde(rename = "RpsTicket")]
    rps_ticket: String,
}

#[derive(Serialize)]
struct XboxAuthenticateRequest {
    #[serde(rename = "Properties")]
    properties: XboxProperties,
    #[serde(rename = "RelyingParty")]
    relying_party: &'static str,
    #[serde(rename = "TokenType")]
    token_type: &'static str,
}

#[derive(Deserialize)]
#[serde(rename_all = "PascalCase")]
struct XboxAuthenticateResponse {
    token: String,
    display_claims: XboxDisplayClaims,
}

#[derive(Deserialize)]
struct XboxDisplayClaims {
    xui: Vec<XboxUserClaim>,
}

#[derive(Deserialize)]
struct XboxUserClaim {
    uhs: String,
}

#[derive(Serialize)]
struct XstsProperties {
    #[serde(rename = "SandboxId")]
    sandbox_id: &'static str,
    #[serde(rename = "UserTokens")]
    user_tokens: Vec<String>,
}

#[derive(Serialize)]
struct XstsAuthenticateRequest {
    #[serde(rename = "Properties")]
    properties: XstsProperties,
    #[serde(rename = "RelyingParty")]
    relying_party: &'static str,
    #[serde(rename = "TokenType")]
    token_type: &'static str,
}

#[derive(Deserialize)]
#[serde(rename_all = "PascalCase")]
struct XstsAuthenticateResponse {
    token: String,
    display_claims: XboxDisplayClaims,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
struct MinecraftLoginRequest {
    identity_token: String,
}

#[derive(Deserialize)]
#[serde(rename_all = "snake_case")]
struct MinecraftLoginResponse {
    access_token: String,
    expires_in: u64,
}

#[derive(Deserialize)]
struct EntitlementsResponse {
    items: Vec<Entitlement>,
}

#[derive(Deserialize)]
struct Entitlement {
    name: String,
}

#[derive(Deserialize)]
struct MinecraftProfile {
    id: String,
    name: String,
}

#[derive(Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
struct StoredCredentials {
    account: AccountSummary,
    minecraft_access_token: String,
    microsoft_refresh_token: Option<String>,
}

fn http_client() -> Result<reqwest::Client, String> {
    reqwest::Client::builder()
        .connect_timeout(Duration::from_secs(10))
        .timeout(Duration::from_secs(20))
        .user_agent(concat!("ObsidianClient/", env!("CARGO_PKG_VERSION")))
        .redirect(reqwest::redirect::Policy::none())
        .build()
        .map_err(|_| "Não foi possível preparar a conexão segura de autenticação.".to_owned())
}

fn validate_client_id(value: &str) -> Result<(), String> {
    let bytes = value.as_bytes();
    if bytes.len() != 36
        || !bytes.iter().enumerate().all(|(index, byte)| {
            if matches!(index, 8 | 13 | 18 | 23) {
                *byte == b'-'
            } else {
                byte.is_ascii_hexdigit()
            }
        })
    {
        return Err("A configuração pública do Microsoft Client ID está ausente ou inválida. Configure VITE_MICROSOFT_CLIENT_ID com o ID de um aplicativo público registrado para contas Microsoft pessoais.".to_owned());
    }
    Ok(())
}

fn validated_verification_uri(value: &str) -> Result<String, String> {
    let url = reqwest::Url::parse(value)
        .map_err(|_| "A Microsoft retornou um endereço de verificação inválido.".to_owned())?;
    if url.scheme() != "https"
        || url.host_str() != Some("microsoft.com")
        || url.port().is_some()
        || !url.username().is_empty()
        || url.password().is_some()
        || !matches!(url.path(), "/link" | "/devicelogin")
    {
        return Err("A Microsoft retornou um endereço de verificação não autorizado.".to_owned());
    }
    Ok(url.to_string())
}

fn append_auth_chunk(bytes: &mut Vec<u8>, chunk: &[u8]) -> Result<(), String> {
    if bytes.len().saturating_add(chunk.len()) > MAX_AUTH_RESPONSE_BYTES {
        return Err("A resposta de autenticação excedeu o limite de tamanho permitido.".to_owned());
    }
    bytes.extend_from_slice(chunk);
    Ok(())
}

async fn bounded_auth_body(response: reqwest::Response) -> Result<Vec<u8>, String> {
    if response
        .content_length()
        .is_some_and(|length| length > MAX_AUTH_RESPONSE_BYTES as u64)
    {
        return Err("A resposta de autenticação excedeu o limite de tamanho permitido.".to_owned());
    }

    let mut bytes = Vec::new();
    let mut stream = response.bytes_stream();
    while let Some(chunk) = stream.next().await {
        let chunk = chunk
            .map_err(|_| "A conexão foi interrompida durante a autenticação.".to_owned())?;
        append_auth_chunk(&mut bytes, &chunk)?;
    }
    Ok(bytes)
}

async fn response_json<T: DeserializeOwned>(response: reqwest::Response, service: &str) -> Result<T, String> {
    if !response.status().is_success() {
        return Err(format!("O serviço de autenticação {service} recusou a solicitação (HTTP {}).", response.status().as_u16()));
    }
    let body = bounded_auth_body(response).await?;
    serde_json::from_slice(&body)
        .map_err(|_| format!("O serviço de autenticação {service} retornou uma resposta inválida."))
}

#[tauri::command]
pub async fn begin_device_login(
    state: State<'_, AuthState>,
    client_id: String,
) -> Result<DeviceLoginPrompt, String> {
    validate_client_id(&client_id)?;
    let response = http_client()?
        .post(DEVICE_CODE_URL)
        .form(&[
            ("client_id", client_id.as_str()),
            ("scope", "XboxLive.signin offline_access"),
        ])
        .send()
        .await
        .map_err(|_| "Não foi possível iniciar o login da Microsoft.".to_owned())?;
    let device: DeviceCodeResponse = response_json(response, "Microsoft Identity").await?;
    if device.device_code.is_empty() || device.user_code.is_empty() || !(60..=1800).contains(&device.expires_in) {
        return Err("A Microsoft retornou dados de login incompletos ou fora dos limites esperados.".to_owned());
    }
    let verification_uri = validated_verification_uri(&device.verification_uri)?;
    let poll_interval = Duration::from_secs(device.interval.unwrap_or(5).clamp(5, 60));
    let now = Instant::now();
    let prompt = DeviceLoginPrompt {
        verification_uri,
        user_code: device.user_code,
        expires_in_seconds: device.expires_in,
        interval_seconds: poll_interval.as_secs(),
    };
    *state.pending.lock().await = Some(PendingLogin {
        client_id,
        device_code: device.device_code,
        expires_at: now + Duration::from_secs(device.expires_in),
        poll_interval,
        next_poll_at: now + poll_interval,
    });
    Ok(prompt)
}

#[tauri::command]
pub async fn poll_device_login(state: State<'_, AuthState>) -> Result<Option<AccountSummary>, String> {
    let (client_id, device_code) = {
        let mut pending = state.pending.lock().await;
        let flow = pending.as_mut().ok_or_else(|| "Não há um login Microsoft em andamento.".to_owned())?;
        let now = Instant::now();
        if now >= flow.expires_at {
            *pending = None;
            return Err("O código de login expirou. Inicie um novo login para continuar.".to_owned());
        }
        if now < flow.next_poll_at {
            return Ok(None);
        }
        flow.next_poll_at = now + flow.poll_interval;
        (flow.client_id.clone(), flow.device_code.clone())
    };

    let response = http_client()?
        .post(TOKEN_URL)
        .form(&[
            ("client_id", client_id.as_str()),
            ("grant_type", "urn:ietf:params:oauth:grant-type:device_code"),
            ("device_code", device_code.as_str()),
        ])
        .send()
        .await
        .map_err(|_| "Não foi possível consultar o status do login Microsoft.".to_owned())?;

    if response.status().is_success() {
        let microsoft: MicrosoftTokenResponse = response_json(response, "Microsoft Identity").await?;
        state.pending.lock().await.take();
        let account = authenticate_minecraft_account(microsoft).await?;
        return Ok(Some(account));
    }

    let body = bounded_auth_body(response).await?;
    let oauth_error: OAuthError = serde_json::from_slice(&body)
        .map_err(|_| "A Microsoft retornou uma resposta de login inválida.".to_owned())?;
    match oauth_error.error.as_str() {
        "authorization_pending" => Ok(None),
        "slow_down" => {
            let mut pending = state.pending.lock().await;
            if let Some(flow) = pending.as_mut() {
                flow.poll_interval = (flow.poll_interval + Duration::from_secs(5)).min(Duration::from_secs(60));
                flow.next_poll_at = Instant::now() + flow.poll_interval;
            }
            Ok(None)
        }
        "authorization_declined" => {
            state.pending.lock().await.take();
            Err("O login Microsoft foi cancelado na página de autorização.".to_owned())
        }
        "expired_token" => {
            state.pending.lock().await.take();
            Err("O código de login expirou. Inicie um novo login para continuar.".to_owned())
        }
        _ => {
            state.pending.lock().await.take();
            Err("A Microsoft não concluiu o login. Confira a conta e tente novamente.".to_owned())
        }
    }
}

#[tauri::command]
pub async fn cancel_device_login(state: State<'_, AuthState>) -> Result<(), String> {
    state.pending.lock().await.take();
    Ok(())
}

async fn authenticate_minecraft_account(microsoft: MicrosoftTokenResponse) -> Result<AccountSummary, String> {
    let client = http_client()?;
    let xbox_request = XboxAuthenticateRequest {
        properties: XboxProperties {
            auth_method: "RPS",
            site_name: "user.auth.xboxlive.com",
            rps_ticket: format!("d={}", microsoft.access_token),
        },
        relying_party: "http://auth.xboxlive.com",
        token_type: "JWT",
    };
    let xbox_response = client
        .post(XBOX_AUTH_URL)
        .header(CONTENT_TYPE, "application/json")
        .json(&xbox_request)
        .send()
        .await
        .map_err(|_| "Não foi possível autenticar a conta nos serviços Xbox.".to_owned())?;
    let xbox: XboxAuthenticateResponse = response_json(xbox_response, "Xbox Live").await?;
    if xbox.display_claims.xui.is_empty() {
        return Err("A conta Xbox não retornou um identificador de usuário.".to_owned());
    }

    let xsts_request = XstsAuthenticateRequest {
        properties: XstsProperties {
            sandbox_id: "RETAIL",
            user_tokens: vec![xbox.token],
        },
        relying_party: "rp://api.minecraftservices.com/",
        token_type: "JWT",
    };
    let xsts_response = client
        .post(XSTS_AUTH_URL)
        .header(CONTENT_TYPE, "application/json")
        .json(&xsts_request)
        .send()
        .await
        .map_err(|_| "Não foi possível validar a sessão Xbox para o Minecraft.".to_owned())?;
    let xsts: XstsAuthenticateResponse = response_json(xsts_response, "Xbox Security Token Service").await?;
    let xsts_uhs = xsts.display_claims.xui.first().ok_or_else(|| "A Microsoft não retornou o identificador Xbox necessário.".to_owned())?;

    let minecraft_response = client
        .post(MINECRAFT_LOGIN_URL)
        .json(&MinecraftLoginRequest {
            identity_token: format!("XBL3.0 x={};{}", xsts_uhs.uhs, xsts.token),
        })
        .send()
        .await
        .map_err(|_| "Não foi possível criar uma sessão dos serviços Minecraft.".to_owned())?;
    let minecraft: MinecraftLoginResponse = response_json(minecraft_response, "Minecraft Services").await?;

    let entitlements_response = client
        .get(MINECRAFT_ENTITLEMENTS_URL)
        .bearer_auth(&minecraft.access_token)
        .send()
        .await
        .map_err(|_| "Não foi possível verificar a licença Minecraft desta conta.".to_owned())?;
    let entitlements: EntitlementsResponse = response_json(entitlements_response, "Minecraft Entitlements").await?;
    let owns_game = entitlements.items.iter().any(|item| {
        matches!(item.name.as_str(), "game_minecraft" | "product_minecraft")
    });
    if !owns_game {
        return Err("Esta conta Microsoft não possui uma licença Java Edition elegível para iniciar o jogo.".to_owned());
    }

    let profile_response = client
        .get(MINECRAFT_PROFILE_URL)
        .bearer_auth(&minecraft.access_token)
        .send()
        .await
        .map_err(|_| "Não foi possível obter o perfil Java Edition desta conta.".to_owned())?;
    let profile: MinecraftProfile = response_json(profile_response, "Minecraft Profile").await?;
    if profile.id.len() != 32 || !profile.id.bytes().all(|byte| byte.is_ascii_hexdigit()) || profile.name.is_empty() {
        return Err("O perfil Minecraft retornado não passou pela validação.".to_owned());
    }

    let expires_at_unix = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap_or_default()
        .as_secs()
        .saturating_add(minecraft.expires_in);
    let account = AccountSummary {
        username: profile.name,
        uuid: profile.id,
        expires_at_unix,
    };
    let credentials = StoredCredentials {
        account: account.clone(),
        minecraft_access_token: minecraft.access_token,
        microsoft_refresh_token: microsoft.refresh_token,
    };
    store_credentials(&credentials)?;
    Ok(account)
}

fn credential_entry() -> Result<Entry, String> {
    Entry::new(KEYRING_SERVICE, KEYRING_ACCOUNT)
        .map_err(|_| "Não foi possível acessar o cofre de credenciais do sistema.".to_owned())
}

fn store_credentials(credentials: &StoredCredentials) -> Result<(), String> {
    let serialized = serde_json::to_string(credentials)
        .map_err(|_| "Não foi possível preparar a sessão da conta para armazenamento.".to_owned())?;
    credential_entry()?
        .set_password(&serialized)
        .map_err(|_| "O sistema operacional não conseguiu armazenar a sessão no cofre seguro.".to_owned())
}

#[tauri::command]
pub fn saved_account() -> Result<Option<AccountSummary>, String> {
    match credential_entry()?.get_password() {
        Ok(serialized) => {
            let credentials: StoredCredentials = serde_json::from_str(&serialized)
                .map_err(|_| "A sessão armazenada está inválida. Remova a conta e conecte-a novamente.".to_owned())?;
            Ok(Some(credentials.account))
        }
        Err(keyring::Error::NoEntry) => Ok(None),
        Err(_) => Err("Não foi possível ler a sessão do cofre seguro do sistema.".to_owned()),
    }
}

#[tauri::command]
pub fn sign_out() -> Result<(), String> {
    match credential_entry()?.delete_credential() {
        Ok(()) | Err(keyring::Error::NoEntry) => Ok(()),
        Err(_) => Err("O sistema operacional não conseguiu remover a sessão do cofre seguro.".to_owned()),
    }
}

#[cfg(test)]
mod tests {
    use super::{append_auth_chunk, validate_client_id, validated_verification_uri, MAX_AUTH_RESPONSE_BYTES};

    #[test]
    fn client_id_requires_uuid_shape() {
        assert!(validate_client_id("123e4567-e89b-12d3-a456-426614174000").is_ok());
        assert!(validate_client_id("not-a-client-id").is_err());
        assert!(validate_client_id("123e4567-e89b-12d3-a456-426614174000&redirect_uri=evil").is_err());
    }

    #[test]
    fn authentication_response_body_is_size_bounded() {
        let mut body = Vec::new();
        assert!(append_auth_chunk(&mut body, &vec![b'a'; MAX_AUTH_RESPONSE_BYTES]).is_ok());
        assert_eq!(body.len(), MAX_AUTH_RESPONSE_BYTES);
        assert!(append_auth_chunk(&mut body, b"x").is_err());
    }

    #[test]
    fn device_login_link_is_limited_to_microsoft() {
        assert!(validated_verification_uri("https://microsoft.com/link").is_ok());
        assert!(validated_verification_uri("https://microsoft.com/devicelogin").is_ok());
        assert!(validated_verification_uri("https://evil.example/link").is_err());
        assert!(validated_verification_uri("http://microsoft.com/link").is_err());
    }
}
