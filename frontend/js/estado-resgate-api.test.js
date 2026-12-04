const test = require('node:test');
const assert = require('node:assert/strict');
const { createEstadoResgateApi } = require('./estado-resgate-api.js');

test('consulta, cancelamento e confirmacao usam os endpoints de State e propagam a resposta', async () => {
  const calls = [];
  const estado = { resgateId: 99, status: 'AGUARDANDO_UTILIZACAO' };
  const api = createEstadoResgateApi(async (...args) => { calls.push(args); return estado; });
  assert.equal(await api.consultar(99), estado);
  assert.equal(await api.cancelar(4, 99), estado);
  assert.equal(await api.confirmar(5, 99), estado);
  assert.deepEqual(calls, [
    ['http://localhost:8080/api/resgates/99'],
    ['http://localhost:8080/api/alunos/4/resgates/99/cancelar', { method: 'POST' }],
    ['http://localhost:8080/api/empresas/5/resgates/99/confirmar', { method: 'POST' }]
  ]);
});

test('conflitos e falhas do backend sao propagados para a tela', async () => {
  const erro = Object.assign(new Error('Estado terminal'), { status: 409 });
  const api = createEstadoResgateApi(async () => { throw erro; });
  await assert.rejects(api.cancelar(4, 99), error => error === erro);
  await assert.rejects(api.confirmar(5, 99), error => error === erro);
});
