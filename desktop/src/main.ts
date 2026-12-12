import "./style.css";

const root = document.querySelector<HTMLDivElement>("#app");
if (!root) throw new Error("App root missing");

root.innerHTML = `
  <div class="shell">
    <aside class="rail">
      <div class="mark">J</div>
      <div class="rail-label">JARVIS V2</div>
      <div class="rail-status"><i></i> DESKTOP</div>
    </aside>
    <main class="content">
      <header><div><small>PERSONAL AI SYSTEM</small><h1>Central de dispositivos</h1></div><span class="pill">NÚCLEO LOCAL</span></header>
      <section class="hero">
        <div class="orb"><span></span></div>
        <div><h2>Seu ecossistema Jarvis</h2><p>O companion Windows está preparado para receber o protocolo de pareamento seguro com Android e TV.</p></div>
      </section>
      <section class="grid">
        <article><small>ANDROID</small><h3>Telefone</h3><p id="phone-state">Aguardando módulo de pareamento</p><button id="pair">CONFIGURAR CONEXÃO</button></article>
        <article><small>ANDROID TV</small><h3>Televisão</h3><p id="tv-state">Aguardando receptor TV</p><button id="tv" disabled>INDISPONÍVEL NESTA VERSÃO</button></article>
      </section>
      <section class="log"><small>ATIVIDADE DO SISTEMA</small><p>Interface desktop Tauri + TypeScript inicializada.</p><p>O transporte entre dispositivos ainda não está ativado; nenhum dispositivo foi conectado.</p></section>
    </main>
  </div>
`;

document.querySelector<HTMLButtonElement>("#pair")?.addEventListener("click", () => {
  const state = document.querySelector<HTMLParagraphElement>("#phone-state");
  if (state) state.textContent = "O serviço de pareamento Android ainda precisa ser implementado e habilitado no telefone.";
});
