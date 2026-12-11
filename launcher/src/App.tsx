import { useEffect, useState } from 'react';
import { invoke, isTauri } from '@tauri-apps/api/core';
import { getPlatformLabel } from './lib/runtime';

type RuntimeInfo = { version: string; platform: string };
type Section = 'home' | 'library' | 'mods' | 'settings';

const navigation: { id: Section; label: string; icon: string }[] = [
  { id: 'home', label: 'Início', icon: '◈' },
  { id: 'library', label: 'Instalações', icon: '▣' },
  { id: 'mods', label: 'Mods', icon: '✳' },
];

function App() {
  const [section, setSection] = useState<Section>('home');
  const [runtime, setRuntime] = useState<RuntimeInfo | null>(null);
  const [desktop] = useState(() => isTauri());

  useEffect(() => {
    if (!desktop) return;
    let mounted = true;
    invoke<RuntimeInfo>('runtime_info')
      .then((result) => { if (mounted) setRuntime(result); })
      .catch(() => { if (mounted) setRuntime(null); });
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
            <button
              className={`nav-item${section === item.id ? ' is-active' : ''}`}
              key={item.id}
              onClick={() => setSection(item.id)}
              aria-current={section === item.id ? 'page' : undefined}
            >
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
          <div className="profile-card">
            <div className="profile-avatar" aria-hidden="true">O</div>
            <div className="profile-copy"><strong>Perfil local</strong><span>Conta ainda não conectada</span></div>
            <span className="profile-dot" aria-hidden="true" />
          </div>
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
        {section === 'library' && <LibraryPage />}
        {section === 'mods' && <ComingSoonPage title="Seu client, do seu jeito." description="O gerenciador de módulos chega junto com a primeira build Fabric. A base do projeto está sendo preparada para manter compatibilidade e desempenho." icon="✳" />}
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
            <button className="primary-button" disabled title="Disponível quando a instalação do jogo estiver implementada">
              <span aria-hidden="true">▶</span> JOGAR
            </button>
            <span className="action-note">Instalação do jogo ainda não disponível</span>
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
        <SetupCard number="01" title="Conecte sua conta" detail="Autenticação segura da Microsoft" status="Planejado" icon="◎" />
        <SetupCard number="02" title="Prepare o jogo" detail="Instalação verificada do Minecraft" status="Planejado" icon="▧" />
        <SetupCard number="03" title="Personalize seu client" detail="HUD, módulos e preferências" status="Planejado" icon="✳" />
      </section>
      <footer className="page-footer"><span>Construído com intenção. <span className="footer-heart">◆</span></span><span>{runtime ? `${platform} · ` : ''}OBSIDIAN CLIENT <span className="footer-version">0.1.0</span></span></footer>
    </div>
  );
}

function SetupCard({ number, title, detail, status, icon }: { number: string; title: string; detail: string; status: string; icon: string }) {
  return (
    <article className="setup-card">
      <div className="setup-card-top"><span className="setup-number">{number}</span><span className="setup-icon" aria-hidden="true">{icon}</span></div>
      <h3>{title}</h3><p>{detail}</p>
      <div className="setup-status"><span className="status-ring" />{status}</div>
    </article>
  );
}

function LibraryPage() {
  return <div className="page-content secondary-page"><div className="eyebrow"><span className="eyebrow-line" /> BIBLIOTECA</div><h1>Suas instalações.</h1><p className="secondary-lead">Perfis do Minecraft e versões serão organizados aqui.</p><div className="empty-state"><div className="empty-symbol">▣</div><strong>Nenhuma instalação ainda</strong><span>A instalação segura do jogo será implementada na próxima etapa do launcher.</span></div></div>;
}

function ComingSoonPage({ title, description, icon }: { title: string; description: string; icon: string }) {
  return <div className="page-content secondary-page"><div className="eyebrow"><span className="eyebrow-line" /> PRÓXIMOS PASSOS</div><h1>{title}</h1><p className="secondary-lead">{description}</p><div className="empty-state"><div className="empty-symbol">{icon}</div><strong>Fazendo a base primeiro</strong><span>A interface vai ganhar recursos à medida que os módulos reais forem implementados e testados.</span></div></div>;
}

function SettingsPage({ runtime }: { runtime: RuntimeInfo | null }) {
  return <div className="page-content secondary-page"><div className="eyebrow"><span className="eyebrow-line" /> PREFERÊNCIAS</div><h1>Configurações.</h1><p className="secondary-lead">Informações desta build e do ambiente de execução.</p><div className="settings-list"><div className="settings-row"><span>Versão do launcher</span><strong>0.1.0</strong></div><div className="settings-row"><span>Ambiente</span><strong>{runtime ? 'Aplicativo desktop' : 'Prévia web'}</strong></div><div className="settings-row"><span>Sistema</span><strong>{runtime ? getPlatformLabel(runtime.platform) : 'Aguardando Tauri'}</strong></div><div className="settings-row"><span>Estado</span><strong className="state-value"><span className="status-dot" /> Fundação do projeto</strong></div></div></div>;
}

export default App;
