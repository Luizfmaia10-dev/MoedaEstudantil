(function initializeEstadoResgate(root) {
  const BASE = 'http://localhost:8080/api';
  const ROTULOS = {
    SOLICITADO: 'Solicitado',
    AGUARDANDO_UTILIZACAO: 'Aguardando utilização',
    CONFIRMADO: 'Confirmado',
    CANCELADO: 'Cancelado',
    EXPIRADO: 'Expirado'
  };

  function createEstadoResgateApi(request) {
    const id = encodeURIComponent;
    return {
      consultar: resgateId => request(`${BASE}/resgates/${id(resgateId)}`),
      cancelar: (alunoId, resgateId) => request(`${BASE}/alunos/${id(alunoId)}/resgates/${id(resgateId)}/cancelar`, { method: 'POST' }),
      confirmar: (empresaId, resgateId) => request(`${BASE}/empresas/${id(empresaId)}/resgates/${id(resgateId)}/confirmar`, { method: 'POST' })
    };
  }

  const statusResgateRotulo = status => ROTULOS[status] || status;
  if (root.AppHttp) root.estadoResgateApi = createEstadoResgateApi(root.AppHttp.request);
  root.statusResgateRotulo = statusResgateRotulo;
  if (typeof module !== 'undefined' && module.exports) module.exports = { createEstadoResgateApi, statusResgateRotulo };
})(typeof window !== 'undefined' ? window : globalThis);
