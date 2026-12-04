document.addEventListener('DOMContentLoaded', () => {
  const form = document.getElementById('consultarResgateForm');
  const input = document.getElementById('resgateIdEmpresa');
  const consultar = document.getElementById('btnConsultarResgate');
  const confirmar = document.getElementById('btnConfirmarResgate');
  const mensagem = document.getElementById('estadoResgateEmpresa');
  let resgateAtual = null;
  let empresaAtual = null;

  function limpar() {
    resgateAtual = null;
    empresaAtual = null;
    confirmar.hidden = true;
    mensagem.textContent = '';
  }

  function exibir(estado) {
    resgateAtual = estado.resgateId;
    mensagem.textContent = `Resgate #${estado.resgateId} · ${window.statusResgateRotulo(estado.status)} · Cupom: ${estado.codigoCupom || '—'} · Validade: ${AppFormat.date(estado.validade) || '—'}`;
    confirmar.hidden = estado.status !== 'AGUARDANDO_UTILIZACAO';
  }

  input.addEventListener('input', limpar);
  document.getElementById('btnLogout').addEventListener('click', limpar);
  form.addEventListener('submit', async event => {
    event.preventDefault();
    limpar();
    const empresa = window.empresaAuthService.getEmpresaLogada();
    if (!empresa) return;
    consultar.disabled = true;
    input.disabled = true;
    try {
      const estado = await window.estadoResgateApi.consultar(input.value);
      if (window.empresaAuthService.getEmpresaLogada()?.id !== empresa.id) return;
      empresaAtual = empresa.id;
      exibir(estado);
    } catch (err) {
      mensagem.textContent = err.message || 'Não foi possível consultar o resgate.';
    } finally {
      consultar.disabled = false;
      input.disabled = false;
    }
  });

  confirmar.addEventListener('click', async () => {
    const empresa = window.empresaAuthService.getEmpresaLogada();
    if (!empresa || empresa.id !== empresaAtual || !resgateAtual || confirmar.disabled) return;
    confirmar.disabled = true;
    consultar.disabled = true;
    input.disabled = true;
    try {
      const estado = await window.estadoResgateApi.confirmar(empresa.id, resgateAtual);
      if (window.empresaAuthService.getEmpresaLogada()?.id !== empresa.id) return;
      exibir(estado);
      mensagem.textContent += ' · Utilização confirmada com sucesso.';
    } catch (err) {
      confirmar.hidden = true;
      mensagem.textContent = err.message || 'Não foi possível confirmar o resgate. Consulte novamente.';
    } finally {
      confirmar.disabled = false;
      consultar.disabled = false;
      input.disabled = false;
    }
  });
});
