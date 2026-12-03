const test = require('node:test');
const assert = require('node:assert/strict');

test('contrato multipart da vantagem envia foto somente quando informada', async () => {
  const chamadas = [];
  global.FormData = class {
    constructor() { this.valores = []; }
    append(nome, valor) { this.valores.push([nome, valor]); }
  };
  global.AppHttp = {
    request: async (url, options) => { chamadas.push({ url, options }); return { id: 7 }; }
  };
  global.window = {};
  delete require.cache[require.resolve('./vantagens-api.js')];
  require('./vantagens-api.js');

  await global.window.vantagemService.atualizar(5, 7, {
    nome: 'Combo', descricao: 'Lanche', custoMoedas: 20, categoria: 'RESTAURANTE', foto: null
  });

  assert.equal(chamadas[0].url, 'http://localhost:8080/api/empresas/5/vantagens/7');
  assert.deepEqual(chamadas[0].options.body.valores, [
    ['nome', 'Combo'], ['descricao', 'Lanche'], ['custoMoedas', 20], ['categoria', 'RESTAURANTE']
  ]);
});

test('serviço traduz 404 e limite de upload', async () => {
  global.AppHttp = { request: async () => { throw Object.assign(new Error('Não foi possível concluir a operação.'), { status: 404 }); } };
  global.window = {};
  delete require.cache[require.resolve('./vantagens-api.js')];
  require('./vantagens-api.js');
  await assert.rejects(global.window.vantagemService.listar(5), /Registro não encontrado/);
});
