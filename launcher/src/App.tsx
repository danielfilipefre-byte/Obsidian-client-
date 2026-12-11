import { useEffect, useRef, useState } from 'react';
import { invoke, isTauri } from '@tauri-apps/api/core';
import { openUrl } from '@tauri-apps/plugin-opener';
import { getPlatformLabel } from './lib/runtime';

type RuntimeInfo = { version: string; platform: string };
type AccountSummary = { username: string; uuid: string; expiresAtUnix: number };
type DeviceLoginPrompt = { verificationUri: string; userCode: string; expiresInSeconds: number; intervalSeconds: number };
type VersionSummary = { id: string; releaseTime: string; kind: string };
type VersionCatalog = { latestRelease: string; latestSnapshot: string; releases: VersionSummary[] };
type VersionDetails = { id: string; kind: string; mainClass: string; clientArtifact: { sha1: string; size: number; url: string } };
type Section = 'home' | 'library' | 'mods' | 'account' | 'settings';

const navigation: { id: Section; label: string; icon: string }[] = [
  { id: 'home', label: 'Início', icon: '◈' },
  { id: 'library', label: 'Instalações', icon: '▣' },
  { id: 'mods', label: 'Mods', icon: '✳' },
  { id: 'account', label: 'Conta', icon: '◎' },
];

function App() {
  const [section, setSection] = useState<Section>('home');
  const [runtime, setRuntime] = useState<RuntimeInfo | null>(null);
  const [account, setAccount] = useState<AccountSummary | null>(null);
  const [desktop] = useState(() => isTauri());

  useEffect(() => {
    if (!desktop) return;
    let mounted = true;
    invoke<RuntimeInfo>('runtime_info').then((result) => { if (mounted) setRuntime(result); }).catch(() => undefined);
    invoke<AccountSummary | null>('saved_account').then((result) => { if (mounted) setAccount(result); }).catch(() => undefined);
    return () => { mounted = false; };
  }, [desktop]);

  const currentLabel = navigation.find((item) => item.id === section)?.label ?? 'Configurações';

  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Navegação principal">
        <button className="brand" onClick={() => setSection('home')} aria-label="Obsidian Client, início">
          <span className="brand-mark" aria-hidden="true"><span /></span>
          <span className="brand-copy"><strong>OBSIDIAN</strong><small>CLIENT</small></span>
        </button>

        <div className="workspace-label">WORKSPACE</div>
        <nav className="navigation">
          {navigation.map((item) => (
            <button className={`nav-item${section === item.id ? ' is-active' : ''}`} key={item.id} onClick={() => setSection(item.id)} aria-current={section === item.id ? 'page' : undefined}>
              <span className="nav-icon" aria-hidden="true">{item.icon}</span>
              <span>{item.label}</span>
              {item.id === 'mods' && <span className="nav-soon">EM BREVE</span>}
            </button>
          ))}
        </nav>

        <div className="sidebar-bottom">
          <div className="sidebar-divider" />
          <button className={`nav-item${section === 'settings' ? ' is-active' : ''}`} onClick={() => setSection('settings')} aria-current={section === 'settings' ? 'page' : undefined}>
            <span className="nav-icon" aria-hidden="true">⚙</span><span>Configurações</span>
          </button>
          <button className="profile-card" onClick={() => setSection('account')} aria-label="Abrir conta Microsoft">
            <span className="profile-avatar" aria-hidden="true">{account?.username.slice(0, 1).toUpperCase() ?? 'O'}</span>
            <span className="profile-copy"><strong>{account?.username ?? 'Perfil local'}</strong><span>{account ? 'Conta Microsoft conectada' : 'Conta ainda não conectada'}</span></span>
            <span className={`profile-dot${account ? ' is-connected' : ''}`} aria-hidden="true" />
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumb"><span>OBSIDIAN</span><i>/</i><strong>{currentLabel}</strong></div>
          <div className="topbar-meta">
            <span className="build-chip"><span className="status-dot" />{desktop ? 'DESKTOP' : 'PRÉVIA WEB'}{runtime ? ` · ${runtime.version}` : ''}</span>
            <button className="icon-button" aria-label="Abrir configurações" onClick={() => setSection('settings')}>⌘</button>
          </div>
        </header>

        {section === 'home' && <HomePage runtime={runtime} />}
        {section === 'library' && <LibraryPage desktop={desktop} />}
        {section === 'mods' && <ComingSoonPage title="Seu client, do seu jeito." description="O gerenciador de módulos chega junto com a primeira build Fabric. A base do projeto está sendo preparada para manter compatibilidade e desempenho." icon="✳" />}
        {section === 'account' && <AccountPage desktop={desktop} account={account} onAccountChange={setAccount} />}
        {section === 'settings' && <SettingsPage runtime={runtime} />}
      </main>
    </div>
  );
}

function HomePage({ runtime }: { runtime: RuntimeInfo | null }) {
  const platform = getPlatformLabel(runtime?.platform);
  return (
    <div className="page-content home-page">
      <section className="hero-card">
        <div className="hero-copy">
          <div className="eyebrow"><span className="eyebrow-line" /> ESTÁGIO DE DESENVOLVIMENTO</div>
          <h1>Seu próximo<br />mundo começa <em>aqui.</em></h1>
          <p>Um espaço mais leve para entrar no jogo. Estamos construindo a fundação do Obsidian Client — com cuidado em cada detalhe.</p>
          <div className="hero-actions">
            <button className="primary-button" disabled title="Disponível quando o instalador completo estiver implementado"><span aria-hidden="true">▶</span> JOGAR</button>
            <span className="action-note">Instalação completa ainda não disponível</span>
          </div>
          <div className="hero-footnote"><span className="tiny-orb" /> FABRIC <span className="foot-separator">·</span> MINECRAFT 1.21.1 <span className="foot-separator">·</span> JAVA 21</div>
        </div>
        <div className="hero-art" aria-hidden="true">
          <div className="orbital orbital-one" /><div className="orbital orbital-two" />
          <div className="crystal"><span className="crystal-face face-left" /><span className="crystal-face face-right" /><span className="crystal-face face-top" /></div>
          <span className="art-label art-label-top">OBSIDIAN / 001</span><span className="art-label art-label-bottom">BUILT FOR YOUR WORLD</span>
          <span className="art-cross cross-one">+</span><span className="art-cross cross-two">+</span>
        </div>
      </section>

      <div className="section-heading"><div><span className="eyebrow muted">SEU ESPAÇO</span><h2>Pronto para preparar</h2></div><span className="section-index">01 — 03</span></div>
      <section className="setup-grid" aria-label="Etapas de configuração">
        <SetupCard number="01" title="Conecte sua conta" detail="Login Microsoft com armazenamento seguro" status="Em desenvolvimento" icon="◎" />
        <SetupCard number="02" title="Prepare o jogo" detail="Versões oficiais com integridade verificada" status="Em desenvolvimento" icon="▧" />
        <SetupCard number="03" title="Personalize seu client" detail="HUD, módulos e preferências" status="Planejado" icon="✳" />
      </section>
      <footer className="page-footer"><span>Construído com intenção. <span className="footer-heart">◆</span></span><span>{runtime ? `${platform} · ` : ''}OBSIDIAN CLIENT <span className="footer-version">0.1.0</span></span></footer>
    </div>
  );
}

function SetupCard({ number, title, detail, status, icon }: { number: string; title: string; detail: string; status: string; icon: string }) {
  return <article className="setup-card"><div className="setup-card-top"><span className="setup-number">{number}</span><span className="setup-icon" aria-hidden="true">{icon}</span></div><h3>{title}</h3><p>{detail}</p><div className="setup-status"><span className="status-ring" />{status}</div></article>;
}

function LibraryPage({ desktop }: { desktop: boolean }) {
  const [catalog, setCatalog] = useState<VersionCatalog | null>(null);
  const [details, setDetails] = useState<VersionDetails | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(desktop);

  useEffect(() => {
    if (!desktop) return;
    let mounted = true;
    invoke<VersionCatalog>('get_release_catalog')
      .then((result) => { if (mounted) { setCatalog(result); setError(null); } })
      .catch((reason: unknown) => { if (mounted) setError(errorMessage(reason)); })
      .finally(() => { if (mounted) setLoading(false); });
    return () => { mounted = false; };
  }, [desktop]);

  async function inspectVersion(versionId: string) {
    setDetails(null);
    setError(null);
    try {
      setDetails(await invoke<VersionDetails>('get_version_details', { versionId }));
    } catch (reason) {
      setError(errorMessage(reason));
    }
  }

  return (
    <div className="page-content secondary-page">
      <div className="eyebrow"><span className="eyebrow-line" /> BIBLIOTECA</div>
      <h1>Versões oficiais.</h1>
      <p className="secondary-lead">O launcher consulta o manifesto oficial e confere a integridade dos metadados antes de exibir uma versão.</p>
      {!desktop && <div className="notice-card"><strong>Abra o aplicativo desktop</strong><span>A prévia web não acessa serviços de instalação. A consulta é feita pelo backend nativo do launcher.</span></div>}
      {loading && <div className="notice-card">Consultando o catálogo oficial do Minecraft…</div>}
      {error && <div className="notice-card notice-error" role="alert">{error}</div>}
      {catalog && <>
        <div className="version-summary"><span className="eyebrow muted">VERSÃO ESTÁVEL MAIS RECENTE</span><strong>{catalog.latestRelease}</strong><span>Snapshot atual: {catalog.latestSnapshot}</span></div>
        <div className="version-list" aria-label="Versões estáveis recentes">
          {catalog.releases.slice(0, 8).map((version) => <button className="version-row" key={version.id} onClick={() => void inspectVersion(version.id)}><span><strong>{version.id}</strong><small>{new Date(version.releaseTime).toLocaleDateString('pt-BR')}</small></span><span className="version-kind">{version.id === catalog.latestRelease ? 'MAIS RECENTE' : 'RELEASE'}</span></button>)}
        </div>
      </>}
      {details && <div className="notice-card artifact-card"><strong>Metadados de {details.id} verificados</strong><span>SHA-1 do client: <code>{details.clientArtifact.sha1}</code></span><span>Artefato: {(details.clientArtifact.size / 1024 / 1024).toFixed(1)} MB · {details.kind}</span><small>Ainda não há download do jogo: ele só será habilitado após validar a licença da conta conectada.</small></div>}
    </div>
  );
}

function AccountPage({ desktop, account, onAccountChange }: { desktop: boolean; account: AccountSummary | null; onAccountChange: (account: AccountSummary | null) => void }) {
  const [prompt, setPrompt] = useState<DeviceLoginPrompt | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const flowActive = useRef(false);
  const clientId = (import.meta.env.VITE_MICROSOFT_CLIENT_ID ?? '').trim();

  useEffect(() => () => {
    flowActive.current = false;
    void invoke('cancel_device_login').catch(() => undefined);
  }, []);

  async function beginLogin() {
    setBusy(true);
    setMessage(null);
    setPrompt(null);
    try {
      const device = await invoke<DeviceLoginPrompt>('begin_device_login', { clientId });
      setPrompt(device);
      flowActive.current = true;
      try { await openUrl(device.verificationUri); } catch { setMessage('Abra o endereço da Microsoft no navegador e informe o código exibido.'); }
      for (let elapsed = 0; elapsed < device.expiresInSeconds && flowActive.current; elapsed += device.intervalSeconds) {
        await new Promise((resolve) => window.setTimeout(resolve, device.intervalSeconds * 1000));
        if (!flowActive.current) return;
        const saved = await invoke<AccountSummary | null>('poll_device_login');
        if (!flowActive.current) return;
        if (saved) {
          flowActive.current = false;
          onAccountChange(saved);
          setPrompt(null);
          setMessage(`Conta ${saved.username} conectada. A licença Java Edition foi validada.`);
          setBusy(false);
          return;
        }
      }
      if (flowActive.current) {
        flowActive.current = false;
        await invoke('cancel_device_login');
        setPrompt(null);
        setMessage('O código expirou. Inicie um novo login para continuar.');
      }
    } catch (reason) {
      flowActive.current = false;
      await invoke('cancel_device_login').catch(() => undefined);
      setPrompt(null);
      setMessage(errorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  async function cancelLogin() {
    flowActive.current = false;
    setBusy(false);
    setPrompt(null);
    setMessage('Login cancelado.');
    await invoke('cancel_device_login').catch(() => undefined);
  }

  async function signOut() {
    setBusy(true);
    setMessage(null);
    try {
      await invoke('sign_out');
      onAccountChange(null);
      setMessage('A sessão foi removida do cofre seguro do sistema.');
    } catch (reason) {
      setMessage(errorMessage(reason));
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="page-content secondary-page">
      <div className="eyebrow"><span className="eyebrow-line" /> CONTA MICROSOFT</div>
      <h1>{account ? `Olá, ${account.username}.` : 'Sua conta, protegida.'}</h1>
      <p className="secondary-lead">O fluxo oficial valida Microsoft, Xbox Live e os serviços Minecraft. Tokens ficam no cofre de credenciais do sistema operacional; não são enviados à interface.</p>
      {!desktop && <div className="notice-card"><strong>Login disponível no aplicativo desktop</strong><span>A prévia web não acessa o cofre seguro nem inicia autenticação.</span></div>}
      {desktop && account && <div className="account-summary"><div className="account-avatar">{account.username.slice(0, 1).toUpperCase()}</div><div><strong>{account.username}</strong><span>Perfil Java Edition validado · UUID {account.uuid}</span></div><span className="connected-pill"><i /> CONECTADA</span></div>}
      {desktop && !account && !prompt && <div className="notice-card"><strong>Entrar com a Microsoft</strong><span>{clientId ? 'Uma tela de código abre o login oficial da Microsoft. O launcher não solicita nem recebe sua senha.' : 'Falta configurar o ID público do aplicativo Microsoft. Veja launcher/.env.example e docs/development.md.'}</span><button className="secondary-button" disabled={busy || !clientId} onClick={() => void beginLogin()}>{busy ? 'CONECTANDO…' : 'CONECTAR CONTA'}</button></div>}
      {prompt && <div className="device-card"><span className="eyebrow muted">CÓDIGO DE AUTORIZAÇÃO</span><strong className="device-code">{prompt.userCode}</strong><a href={prompt.verificationUri} onClick={(event) => { event.preventDefault(); void openUrl(prompt.verificationUri); }}>Abrir {prompt.verificationUri}</a><span>Insira este código na página da Microsoft. A tela do launcher nunca recebe sua senha.</span><button className="secondary-button" onClick={() => void cancelLogin()}>CANCELAR LOGIN</button></div>}
      {message && <div className={`notice-card ${message.includes('não foi possível') || message.includes('inválid') || message.includes('não possui') ? 'notice-error' : ''}`} role="status">{message}</div>}
      {desktop && account && <button className="text-button" disabled={busy} onClick={() => void signOut()}>Remover conta deste dispositivo</button>}
      <div className="security-note"><span aria-hidden="true">◇</span><p>Não há client secret embutido. O Client ID é uma configuração pública; o segredo de sessão é persistido apenas no keyring nativo.</p></div>
    </div>
  );
}

function ComingSoonPage({ title, description, icon }: { title: string; description: string; icon: string }) {
  return <div className="page-content secondary-page"><div className="eyebrow"><span className="eyebrow-line" /> PRÓXIMOS PASSOS</div><h1>{title}</h1><p className="secondary-lead">{description}</p><div className="empty-state"><div className="empty-symbol">{icon}</div><strong>Fazendo a base primeiro</strong><span>A interface vai ganhar recursos à medida que os módulos reais forem implementados e testados.</span></div></div>;
}

function SettingsPage({ runtime }: { runtime: RuntimeInfo | null }) {
  return <div className="page-content secondary-page"><div className="eyebrow"><span className="eyebrow-line" /> PREFERÊNCIAS</div><h1>Configurações.</h1><p className="secondary-lead">Informações desta build e do ambiente de execução.</p><div className="settings-list"><div className="settings-row"><span>Versão do launcher</span><strong>0.1.0</strong></div><div className="settings-row"><span>Ambiente</span><strong>{runtime ? 'Aplicativo desktop' : 'Prévia web'}</strong></div><div className="settings-row"><span>Sistema</span><strong>{runtime ? getPlatformLabel(runtime.platform) : 'Aguardando Tauri'}</strong></div><div className="settings-row"><span>Estado</span><strong className="state-value"><span className="status-dot" /> Serviços oficiais em integração</strong></div></div></div>;
}

function errorMessage(error: unknown): string {
  return error instanceof Error ? error.message : String(error);
}

export default App;
