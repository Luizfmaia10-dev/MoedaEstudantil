/**
 * SISTEMA DE MOEDA ESTUDANTIL - TELA DE EXTRATO (RF-006)
 * Lê o usuário da URL (extrato.html?usuarioId=1) e renderiza saldo + movimentações.
 * TODO: trocar o usuarioId da URL pela sessão quando o login existir.
 */

const CATEGORIA_ROTULO = { ENVIO: 'Envio', RESGATE: 'Resgate', TRANSFERENCIA: 'Transferência', OUTRO: 'Outro' };

function mostrarErro(msg) {
  document.getElementById('extratoLoading').style.display = 'none';
  document.getElementById('extratoConteudo').style.display = 'none';
  const el = document.getElementById('extratoErro');
  el.textContent = msg;
  el.style.display = 'block';
}

function renderizar(extrato) {
  document.getElementById('extratoLoading').style.display = 'none';
  document.getElementById('extratoErro').style.display = 'none';
  document.getElementById('extratoConteudo').style.display = 'block';

  document.getElementById('titularNome').textContent = extrato.titularNome;
  document.getElementById('titularTipo').textContent = extrato.titularTipo === 'PROFESSOR' ? 'Professor' : 'Aluno';
  document.getElementById('saldoAtual').textContent = AppFormat.number(extrato.saldoAtual);

  const corpo = document.getElementById('extratoLista');
  const vazio = document.getElementById('extratoVazio');

  if (!extrato.transacoes.length) {
    corpo.innerHTML = '';
    vazio.style.display = 'block';
    return;
  }
  vazio.style.display = 'none';

  corpo.innerHTML = extrato.transacoes.map(t => {
    const entrada = t.movimentacao === 'ENTRADA';
    const documento = t.conteudoDocumento
      ? `<details><summary>${AppFormat.escapeHtml(t.tituloDocumento || 'Documento do resgate')}</summary><p>${AppFormat.escapeHtml(t.conteudoDocumento)}</p><small>Validade: ${AppFormat.date(t.validadeDocumento) || '—'}</small></details>`
      : '';
    const estado = t.statusResgate
      ? `<p class="extrato-meta">Resgate #${AppFormat.escapeHtml(t.id)} · Status: ${AppFormat.escapeHtml(window.statusResgateRotulo(t.statusResgate))}</p>
         <div class="resgate-acoes">
           <button type="button" class="btn-secondary" data-resgate-id="${AppFormat.escapeHtml(t.id)}" data-acao="consultar">Atualizar status</button>
           ${extrato.titularTipo === 'ALUNO' && t.statusResgate === 'AGUARDANDO_UTILIZACAO'
             ? `<button type="button" class="btn-secondary" data-resgate-id="${AppFormat.escapeHtml(t.id)}" data-acao="cancelar">Cancelar e estornar moedas</button>` : ''}
         </div>`
      : '';
    return `
      <li class="extrato-item">
        <div class="extrato-info">
          <span class="extrato-desc">${AppFormat.escapeHtml(t.descricao)}</span>
          <span class="extrato-meta">${AppFormat.date(t.dataHora) || '—'} · ${AppFormat.escapeHtml(CATEGORIA_ROTULO[t.categoria] || t.categoria)}</span>
          ${documento}
          ${estado}
        </div>
        <span class="extrato-valor ${entrada ? 'entrada' : 'saida'}">${entrada ? '+' : '−'}${t.quantidade}</span>
      </li>`;
  }).join('');
}

async function carregar(usuarioId, categoria) {
  document.getElementById('extratoLoading').style.display = 'block';
  try {
    const extrato = await window.extratoService.buscarExtrato(usuarioId, categoria);
    // A consulta aplica tambem a expiracao automatica dos documentos vencidos.
    await Promise.all(extrato.transacoes.filter(t => t.statusResgate).map(async t => {
      t.statusResgate = (await window.estadoResgateApi.consultar(t.id)).status;
    }));
    renderizar(extrato);
  } catch (err) {
    const offline = err instanceof TypeError;
    mostrarErro(offline ? 'Backend indisponível. Inicie o servidor Spring Boot (porta 8080).' : err.message);
  }
}

document.addEventListener('DOMContentLoaded', () => {
  const usuarioId = new URLSearchParams(window.location.search).get('usuarioId');
  if (!usuarioId) {
    mostrarErro('Usuário não informado. Acesse com ?usuarioId=<id> na URL.');
    return;
  }

  const filtro = document.getElementById('filtroCategoria');
  const mensagem = document.getElementById('resgateMensagem');
  document.getElementById('extratoLista').addEventListener('click', async event => {
    const botao = event.target.closest('button[data-resgate-id]');
    if (!botao || botao.disabled) return;
    const botoes = botao.closest('li').querySelectorAll('button');
    botoes.forEach(b => { b.disabled = true; });
    mensagem.textContent = '';
    try {
      if (botao.dataset.acao === 'cancelar') {
        await window.estadoResgateApi.cancelar(usuarioId, botao.dataset.resgateId);
        mensagem.textContent = 'Resgate cancelado. As moedas foram devolvidas ao saldo.';
      }
      await carregar(usuarioId, filtro.value);
    } catch (err) {
      mensagem.textContent = err.message || 'Não foi possível atualizar o resgate.';
      await carregar(usuarioId, filtro.value);
    } finally {
      botoes.forEach(b => { b.disabled = false; });
    }
  });
  filtro.addEventListener('change', () => carregar(usuarioId, filtro.value));
  carregar(usuarioId, '');
});
