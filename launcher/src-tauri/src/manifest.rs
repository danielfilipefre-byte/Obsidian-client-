use futures_util::StreamExt;
use serde::{Deserialize, Serialize};
use sha1::{Digest, Sha1};
use std::time::Duration;

const MANIFEST_URL: &str = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
const MAX_MANIFEST_BYTES: usize = 32 * 1024 * 1024;
const MAX_VERSION_BYTES: usize = 16 * 1024 * 1024;
const MAX_RELEASES: usize = 32;

#[derive(Deserialize)]
struct OfficialManifest {
    latest: LatestVersions,
    versions: Vec<ManifestVersion>,
}

#[derive(Deserialize)]
struct LatestVersions {
    release: String,
    snapshot: String,
}

#[derive(Clone, Deserialize)]
struct ManifestVersion {
    id: String,
    #[serde(rename = "type")]
    kind: String,
    url: String,
    sha1: String,
    #[serde(rename = "releaseTime")]
    release_time: String,
}

#[derive(Deserialize)]
struct VersionMetadata {
    id: String,
    #[serde(rename = "type")]
    kind: String,
    #[serde(rename = "mainClass")]
    main_class: String,
    downloads: VersionDownloads,
}

#[derive(Deserialize)]
struct VersionDownloads {
    client: ClientArtifact,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct VersionCatalog {
    pub latest_release: String,
    pub latest_snapshot: String,
    pub releases: Vec<VersionSummary>,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct VersionSummary {
    pub id: String,
    pub release_time: String,
    pub kind: String,
}

#[derive(Serialize)]
#[serde(rename_all = "camelCase")]
pub struct VersionDetails {
    pub id: String,
    pub kind: String,
    pub main_class: String,
    pub client_artifact: ClientArtifact,
}

#[derive(Serialize, Deserialize)]
#[serde(rename_all = "camelCase")]
pub struct ClientArtifact {
    pub sha1: String,
    pub size: u64,
    pub url: String,
}

fn client() -> Result<reqwest::Client, String> {
    reqwest::Client::builder()
        .connect_timeout(Duration::from_secs(10))
        .timeout(Duration::from_secs(30))
        .user_agent(concat!("ObsidianClient/", env!("CARGO_PKG_VERSION")))
        .redirect(reqwest::redirect::Policy::none())
        .build()
        .map_err(|_| "Não foi possível preparar a conexão segura com os metadados do Minecraft.".to_owned())
}

async fn bounded_body(response: reqwest::Response, limit: usize) -> Result<Vec<u8>, String> {
    if !response.status().is_success() {
        return Err(format!("O serviço oficial de metadados respondeu com HTTP {}.", response.status().as_u16()));
    }
    if response.content_length().is_some_and(|length| length > limit as u64) {
        return Err("O documento oficial excedeu o limite de tamanho permitido.".to_owned());
    }

    let mut bytes = Vec::new();
    let mut stream = response.bytes_stream();
    while let Some(chunk) = stream.next().await {
        let chunk = chunk.map_err(|_| "A conexão foi interrompida durante o recebimento de metadados.".to_owned())?;
        if bytes.len().saturating_add(chunk.len()) > limit {
            return Err("O documento oficial excedeu o limite de tamanho permitido.".to_owned());
        }
        bytes.extend_from_slice(&chunk);
    }
    Ok(bytes)
}

async fn official_manifest() -> Result<OfficialManifest, String> {
    let response = client()?
        .get(MANIFEST_URL)
        .send()
        .await
        .map_err(|_| "Não foi possível conectar ao manifesto oficial do Minecraft.".to_owned())?;
    let body = bounded_body(response, MAX_MANIFEST_BYTES).await?;
    serde_json::from_slice(&body).map_err(|_| "O manifesto oficial do Minecraft possui formato inválido.".to_owned())
}

fn validate_version_id(id: &str) -> Result<(), String> {
    if id.is_empty()
        || id.len() > 128
        || id == "."
        || id == ".."
        || !id.bytes().all(|byte| byte.is_ascii_alphanumeric() || matches!(byte, b'.' | b'_' | b'-'))
    {
        return Err("O identificador da versão é inválido.".to_owned());
    }
    Ok(())
}

fn validate_sha1(value: &str) -> Result<(), String> {
    if value.len() != 40 || !value.bytes().all(|byte| byte.is_ascii_hexdigit()) {
        return Err("O manifesto contém um hash SHA-1 inválido.".to_owned());
    }
    Ok(())
}

fn official_metadata_url(value: &str) -> Result<reqwest::Url, String> {
    let url = reqwest::Url::parse(value).map_err(|_| "O manifesto contém uma URL inválida.".to_owned())?;
    if url.scheme() != "https"
        || url.host_str() != Some("piston-meta.mojang.com")
        || url.port().is_some()
        || !url.username().is_empty()
        || url.password().is_some()
    {
        return Err("O manifesto referencia um host de metadados não autorizado.".to_owned());
    }
    Ok(url)
}

#[tauri::command]
pub async fn get_release_catalog() -> Result<VersionCatalog, String> {
    let manifest = official_manifest().await?;
    validate_version_id(&manifest.latest.release)?;
    validate_version_id(&manifest.latest.snapshot)?;

    let latest_release_exists = manifest.versions.iter().any(|version| {
        version.id == manifest.latest.release && version.kind == "release"
    });
    let latest_snapshot_exists = manifest.versions.iter().any(|version| {
        version.id == manifest.latest.snapshot && version.kind == "snapshot"
    });
    if !latest_release_exists || !latest_snapshot_exists {
        return Err("O manifesto oficial não contém as versões mais recentes anunciadas.".to_owned());
    }

    let releases = manifest
        .versions
        .into_iter()
        .filter(|version| version.kind == "release")
        .take(MAX_RELEASES)
        .map(|version| {
            validate_version_id(&version.id)?;
            Ok(VersionSummary {
                id: version.id,
                release_time: version.release_time,
                kind: version.kind,
            })
        })
        .collect::<Result<Vec<_>, String>>()?;

    Ok(VersionCatalog {
        latest_release: manifest.latest.release,
        latest_snapshot: manifest.latest.snapshot,
        releases,
    })
}

#[tauri::command]
pub async fn get_version_details(version_id: String) -> Result<VersionDetails, String> {
    validate_version_id(&version_id)?;
    let manifest = official_manifest().await?;
    let record = manifest
        .versions
        .into_iter()
        .find(|version| version.id == version_id)
        .ok_or_else(|| "A versão solicitada não consta no manifesto oficial.".to_owned())?;
    validate_sha1(&record.sha1)?;
    let url = official_metadata_url(&record.url)?;

    let response = client()?
        .get(url)
        .send()
        .await
        .map_err(|_| "Não foi possível obter os metadados da versão selecionada.".to_owned())?;
    let body = bounded_body(response, MAX_VERSION_BYTES).await?;
    let actual_hash = format!("{:x}", Sha1::digest(&body));
    if !actual_hash.eq_ignore_ascii_case(&record.sha1) {
        return Err("A verificação de integridade dos metadados da versão falhou.".to_owned());
    }
    let metadata: VersionMetadata = serde_json::from_slice(&body)
        .map_err(|_| "Os metadados oficiais da versão possuem formato inválido.".to_owned())?;
    if metadata.id != version_id {
        return Err("Os metadados retornados não correspondem à versão solicitada.".to_owned());
    }
    validate_sha1(&metadata.downloads.client.sha1)?;
    let artifact_url = reqwest::Url::parse(&metadata.downloads.client.url)
        .map_err(|_| "A versão contém uma URL de artefato inválida.".to_owned())?;
    let host = artifact_url.host_str().unwrap_or_default();
    if artifact_url.scheme() != "https"
        || !(host == "mojang.com" || host.ends_with(".mojang.com"))
        || artifact_url.port().is_some()
        || !artifact_url.username().is_empty()
        || artifact_url.password().is_some()
    {
        return Err("O artefato da versão referencia um host não autorizado.".to_owned());
    }
    if metadata.downloads.client.size == 0 {
        return Err("O manifesto informa um artefato de cliente vazio.".to_owned());
    }

    Ok(VersionDetails {
        id: metadata.id,
        kind: metadata.kind,
        main_class: metadata.main_class,
        client_artifact: metadata.downloads.client,
    })
}

#[cfg(test)]
mod tests {
    use super::{official_metadata_url, validate_sha1, validate_version_id};

    #[test]
    fn version_ids_are_safe_for_lookup_and_paths() {
        assert!(validate_version_id("1.21.1").is_ok());
        assert!(validate_version_id("24w14a").is_ok());
        assert!(validate_version_id("../outside").is_err());
        assert!(validate_version_id("1.21/../../outside").is_err());
        assert!(validate_version_id("").is_err());
    }

    #[test]
    fn hashes_must_be_exact_sha1_hex() {
        assert!(validate_sha1("0123456789abcdef0123456789abcdef01234567").is_ok());
        assert!(validate_sha1("xyz").is_err());
        assert!(validate_sha1("0123456789abcdef0123456789abcdef0123456789").is_err());
    }

    #[test]
    fn metadata_urls_cannot_escape_the_official_host() {
        assert!(official_metadata_url("https://piston-meta.mojang.com/path/version.json").is_ok());
        assert!(official_metadata_url("http://piston-meta.mojang.com/path").is_err());
        assert!(official_metadata_url("https://evil.example/piston-meta.mojang.com").is_err());
        assert!(official_metadata_url("https://user@piston-meta.mojang.com/path").is_err());
    }
}
