const test = require('node:test');
const assert = require('node:assert/strict');
const { readFileSync } = require('node:fs');
const { resolve, sep } = require('node:path');
const { pathToFileURL } = require('node:url');
const { browserResult } = require('../../test-support/chromium.cjs');

const root = resolve(__dirname, '..');
function page(file) {
  return readFileSync(resolve(root, file), 'utf8')
    .replace('<head>', `<head><base href="${pathToFileURL(root + sep).href}">`)
    .replace(/<script src="https:[^"]+"><\/script>/g, '');
}

test('extrato consulta State, cancela uma vez e recarrega saldo, status e estorno no navegador', t => {
  const html = page('extrato.html').replace('<script src="js/core/http.js"></script>', `<script>
    history.replaceState(null, '', window.location.href + '?usuarioId=4');
    window.calls = [];
    let status = 'AGUARDANDO_UTILIZACAO';
    window.AppHttp = { request: async (url, options = {}) => {
      calls.push({ url, method: options.method || 'GET' });
      if (url.endsWith('/cancelar')) { status = 'CANCELADO'; return { resgateId: 99, status }; }
      if (url.endsWith('/resgates/99')) return { resgateId: 99, status };
      return { titularNome: 'Aluno', titularTipo: 'ALUNO', saldoAtual: status === 'CANCELADO' ? 100 : 60,
        transacoes: [{ id: 99, descricao: 'Resgatou lanche', categoria: 'RESGATE', movimentacao: 'SAIDA', quantidade: 40, statusResgate: status },
          ...(status === 'CANCELADO' ? [{ id: 100, descricao: 'Estorno do resgate #99', categoria: 'RESGATE', movimentacao: 'ENTRADA', quantidade: 40 }] : [])] };
    } };
  </script>`);
  const result = browserResult(t, html.replace('</body>', `<pre id="test-result"></pre><script>
    addEventListener('load', async () => {
      try {
        await new Promise(resolve => setTimeout(resolve, 0));
        const before = document.getElementById('extratoLista').textContent;
        const cancel = document.querySelector('[data-acao="cancelar"]');
        cancel.click(); cancel.click();
        await new Promise(resolve => setTimeout(resolve, 0));
        document.getElementById('test-result').textContent = JSON.stringify({ before, after: document.getElementById('extratoLista').textContent,
          saldo: document.getElementById('saldoAtual').textContent, message: document.getElementById('resgateMensagem').textContent,
          canCancel: !!document.querySelector('[data-acao="cancelar"]'), calls });
      } catch (error) { document.getElementById('test-result').textContent = JSON.stringify({ error: error.message, screenError: document.getElementById('extratoErro').textContent }); }
    });
  </script></body>`));
  if (!result) return;
  assert.equal(result.error, undefined);
  assert.match(result.before, /Resgate #99.*Aguardando utilização/);
  assert.equal(result.saldo, '100');
  assert.match(result.after, /Cancelado/);
  assert.match(result.after, /Estorno do resgate #99/);
  assert.match(result.message, /devolvidas/);
  assert.equal(result.canCancel, false);
  assert.equal(result.calls.filter(call => call.method === 'POST').length, 1);
  assert.ok(result.calls.some(call => call.url.endsWith('/resgates/99') && call.method === 'GET'));
});

for (const status of ['AGUARDANDO_UTILIZACAO', 'CONFIRMADO', 'CANCELADO', 'EXPIRADO']) {
  test(`empresa consulta ${status} e oferece confirmacao somente enquanto aguarda utilizacao`, t => {
    const html = page('empresa.html')
      .replace('<script src="js/empresa-api.js"></script>', `<script>
        window.empresaAuthService = { getEmpresaLogada: () => ({ id: 5 }), getMeusDados: async () => ({ id: 5, nome: 'Cantina' }) };
      </script>`)
      .replace('<script src="js/core/http.js"></script>', `<script>
        window.calls = [];
        window.AppHttp = { request: async (url, options = {}) => {
          calls.push({ url, method: options.method || 'GET' });
          return { resgateId: 99, codigoCupom: 'DOC-TESTE', status: options.method === 'POST' ? 'CONFIRMADO' : '${status}' };
        } };
      </script>`);
    const result = browserResult(t, html.replace('</body>', `<pre id="test-result"></pre><script>
      addEventListener('load', async () => {
        document.getElementById('resgateIdEmpresa').value = '99';
        document.getElementById('consultarResgateForm').dispatchEvent(new Event('submit', { cancelable: true }));
        await new Promise(resolve => setTimeout(resolve, 0));
        const button = document.getElementById('btnConfirmarResgate');
        const offered = !button.hidden;
        if (offered) { button.click(); button.click(); await new Promise(resolve => setTimeout(resolve, 0)); }
        document.getElementById('test-result').textContent = JSON.stringify({ offered, hidden: button.hidden, display: getComputedStyle(button).display,
          overflow: document.documentElement.scrollWidth > innerWidth, message: document.getElementById('estadoResgateEmpresa').textContent, calls });
      });
    </script></body>`));
    if (!result) return;
    assert.equal(result.offered, status === 'AGUARDANDO_UTILIZACAO');
    assert.equal(result.hidden, true);
    assert.equal(result.display, 'none');
    assert.equal(result.overflow, false);
    assert.ok(result.calls.some(call => call.url.endsWith('/resgates/99') && call.method === 'GET'));
    assert.equal(result.calls.filter(call => call.method === 'POST').length, status === 'AGUARDANDO_UTILIZACAO' ? 1 : 0);
    if (result.offered) {
      assert.match(result.message, /Confirmado/);
      assert.ok(result.calls.some(call => call.url.endsWith('/empresas/5/resgates/99/confirmar')));
    }
  });
}
