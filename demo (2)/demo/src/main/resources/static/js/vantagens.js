/**
 * SISTEMA DE MOEDA ESTUDANTIL - TELA DE GESTÃO DE VANTAGENS (RF-008 + Strategy Políticas de Benefício)
 * Lê a empresa da URL (vantagens.html?empresaId=5).
 */

const TIPOS_IMAGEM = ['image/jpeg', 'image/png', 'image/webp', 'image/gif'];
const TAMANHO_MAX_BYTES = 5 * 1024 * 1024;

let empresaId = null;
let vantagens = [];
let editandoId = null; // null = criando

const $ = id => document.getElementById(id);

function resumoPolitica(v) {
  const tipo = v.tipoPolitica || 'FIXO';
  if (tipo === 'PERCENTUAL') {
    return `Política Percentual: ${v.valorDesconto || 0}% de desconto`;
  }
  if (tipo === 'PROGRESSIVO') {
    return `Política Progressiva: +${v.percentualPorResgate || 0}% por resgate (até ${v.percentualMaximo || 0}%)`;
  }
  if (tipo === 'POR_PONTUACAO') {
    return `Política por Pontuação: ${v.valorDesconto || 0}% off com ≥ ${v.pontuacaoMinima || 0} moedas recebidas`;
  }
  return v.valorDesconto > 0
    ? `Política Fixa: -${v.valorDesconto} moedas de desconto`
    : 'Política Fixa: preço padrão';
}

function mostrarSomente(estado) {
  $('vantLoading').style.display = estado === 'loading' ? 'block' : 'none';
  $('vantErro').style.display = estado === 'erro' ? 'block' : 'none';
  $('vantVazio').style.display = estado === 'vazio' ? 'block' : 'none';
  $('vantLista').style.display = estado === 'lista' ? 'grid' : 'none';
}

function mostrarErroGeral(err) {
  $('vantErro').textContent = err instanceof TypeError
    ? 'Backend indisponível. Inicie o servidor Spring Boot (porta 8080).'
    : err.message;
  mostrarSomente('erro');
}

function renderizar() {
  if (!vantagens.length) return mostrarSomente('vazio');

  $('vantLista').innerHTML = vantagens.map(v => {
    const url = window.vantagemService.urlFoto(v.fotoUrl);
    const foto = url
      ? `<img class="vant-foto" src="${AppFormat.escapeHtml(url)}" alt="${AppFormat.escapeHtml(v.nome)}">`
      : '<div class="vant-foto">🎁</div>';
    return `
      <li class="vant-card">
        ${foto}
        <div class="vant-corpo">
          <h3>${AppFormat.escapeHtml(v.nome)}</h3>
          <p>${AppFormat.escapeHtml(v.descricao)}</p>
          <span class="vant-custo">${v.custoMoedas} moedas</span>
          <span class="vant-politica">Documento: ${AppFormat.escapeHtml(v.categoria || 'PRODUTO')}</span>
          <span class="vant-politica">${AppFormat.escapeHtml(resumoPolitica(v))}</span>
        </div>
        <div class="vant-acoes">
          <button type="button" data-acao="editar" data-id="${v.id}">Editar</button>
          <button type="button" class="remover" data-acao="remover" data-id="${v.id}">Remover</button>
        </div>
      </li>`;
  }).join('');
  mostrarSomente('lista');
}

async function carregar() {
  mostrarSomente('loading');
  try {
    vantagens = await window.vantagemService.listar(empresaId);
    renderizar();
  } catch (err) {
    mostrarErroGeral(err);
  }
}

/* ---------- Modal e Política ---------- */

function mostrarErroForm(msg) {
  const el = $('formErro');
  el.textContent = msg || '';
  el.style.display = msg ? 'block' : 'none';
}

function atualizarPrevia(src) {
  const img = $('fPrevia');
  if (src) { img.src = src; img.style.display = 'block'; }
  else { img.removeAttribute('src'); img.style.display = 'none'; }
}

function atualizarCamposPolitica() {
  const tipo = $('fTipoPolitica').value;
  $('grupoFixo').hidden = tipo !== 'FIXO';
  $('grupoPercentual').hidden = tipo !== 'PERCENTUAL';
  $('grupoProgressivo').hidden = tipo !== 'PROGRESSIVO';
  $('grupoPorPontuacao').hidden = tipo !== 'POR_PONTUACAO';
}

function abrirModal(vantagem, gatilho) {
  editandoId = vantagem ? vantagem.id : null;
  const tipo = (vantagem && vantagem.tipoPolitica) || 'FIXO';

  $('modalTitulo').textContent = vantagem ? 'Editar vantagem' : 'Nova vantagem';
  $('fNome').value = vantagem ? vantagem.nome : '';
  $('fDescricao').value = vantagem ? vantagem.descricao : '';
  $('fCusto').value = vantagem ? vantagem.custoMoedas : '';
  $('fCategoria').value = vantagem ? (vantagem.categoria || 'PRODUTO') : '';
  $('fTipoPolitica').value = tipo;

  $('fDescontoFixo').value = tipo === 'FIXO' ? (vantagem?.valorDesconto ?? 0) : 0;
  $('fDescontoPercentual').value = tipo === 'PERCENTUAL' ? (vantagem?.valorDesconto ?? '') : '';
  $('fPercentualPorResgate').value = tipo === 'PROGRESSIVO' ? (vantagem?.percentualPorResgate ?? '') : '';
  $('fPercentualMaximo').value = tipo === 'PROGRESSIVO' ? (vantagem?.percentualMaximo ?? '') : '';
  $('fPontuacaoMinima').value = tipo === 'POR_PONTUACAO' ? (vantagem?.pontuacaoMinima ?? '') : '';
  $('fDescontoPontuacao').value = tipo === 'POR_PONTUACAO' ? (vantagem?.valorDesconto ?? '') : '';
  atualizarCamposPolitica();

  $('fFoto').value = '';
  $('fotoDica').textContent = vantagem ? '(deixe vazio para manter a atual)' : '(obrigatória)';
  atualizarPrevia(vantagem ? window.vantagemService.urlFoto(vantagem.fotoUrl) : null);
  mostrarErroForm('');
  if (window.modalGsap) window.modalGsap.openOverlay($('modalFundo'), $('formVantagem'), gatilho);
  else { $('modalFundo').classList.add('aberto'); $('fNome').focus(); }
}

function fecharModal() {
  if (window.modalGsap) return window.modalGsap.closeOverlay($('modalFundo'), $('formVantagem'));
  $('modalFundo').classList.remove('aberto');
  return Promise.resolve();
}

function extrairParametrosPolitica() {
  const tipoPolitica = $('fTipoPolitica').value;
  if (tipoPolitica === 'FIXO') {
    const raw = $('fDescontoFixo').value.trim();
    return { tipoPolitica, valorDesconto: raw === '' ? 0 : Number(raw) };
  }
  if (tipoPolitica === 'PERCENTUAL') {
    return { tipoPolitica, valorDesconto: Number($('fDescontoPercentual').value) };
  }
  if (tipoPolitica === 'PROGRESSIVO') {
    return {
      tipoPolitica,
      percentualPorResgate: Number($('fPercentualPorResgate').value),
      percentualMaximo: Number($('fPercentualMaximo').value)
    };
  }
  if (tipoPolitica === 'POR_PONTUACAO') {
    return {
      tipoPolitica,
      pontuacaoMinima: Number($('fPontuacaoMinima').value),
      valorDesconto: Number($('fDescontoPontuacao').value)
    };
  }
  return { tipoPolitica: 'FIXO', valorDesconto: 0 };
}

function validarFormulario() {
  const nome = $('fNome').value.trim();
  const descricao = $('fDescricao').value.trim();
  const custo = Number($('fCusto').value);
  const categoria = $('fCategoria').value;
  const foto = $('fFoto').files[0];
  const params = extrairParametrosPolitica();

  if (!nome) return 'Informe o nome da vantagem.';
  if (!descricao) return 'Informe a descrição da vantagem.';
  if (!Number.isInteger(custo) || custo <= 0) return 'O custo deve ser um número inteiro maior que zero.';
  if (!categoria) return 'Selecione a categoria do documento.';

  if (params.tipoPolitica === 'FIXO') {
    if (!Number.isInteger(params.valorDesconto) || params.valorDesconto < 0) {
      return 'O desconto fixo deve ser um número inteiro maior ou igual a zero.';
    }
    if (params.valorDesconto >= custo) {
      return 'O desconto fixo deve ser menor que o custo base da vantagem.';
    }
  } else if (params.tipoPolitica === 'PERCENTUAL') {
    if (!Number.isInteger(params.valorDesconto) || params.valorDesconto < 1 || params.valorDesconto > 90) {
      return 'Informe um desconto percentual inteiro entre 1% e 90%.';
    }
  } else if (params.tipoPolitica === 'PROGRESSIVO') {
    if (!Number.isInteger(params.percentualPorResgate) || params.percentualPorResgate < 1 || params.percentualPorResgate > 50) {
      return 'Informe o percentual por resgate entre 1% e 50%.';
    }
    if (!Number.isInteger(params.percentualMaximo) || params.percentualMaximo < params.percentualPorResgate || params.percentualMaximo > 90) {
      return 'O percentual máximo deve estar entre o percentual por resgate e 90%.';
    }
  } else if (params.tipoPolitica === 'POR_PONTUACAO') {
    if (!Number.isInteger(params.pontuacaoMinima) || params.pontuacaoMinima <= 0) {
      return 'Informe uma pontuação mínima maior que zero.';
    }
    if (!Number.isInteger(params.valorDesconto) || params.valorDesconto < 1 || params.valorDesconto > 90) {
      return 'Informe um desconto percentual inteiro entre 1% e 90%.';
    }
  }

  if (!editandoId && !foto) return 'Selecione a foto do produto.';
  if (foto) {
    if (!TIPOS_IMAGEM.includes(foto.type)) return 'Formato de imagem inválido. Use JPG, PNG, WEBP ou GIF.';
    if (foto.size > TAMANHO_MAX_BYTES) return 'A imagem excede o tamanho máximo de 5 MB.';
  }
  return null;
}

async function salvar(evento) {
  evento.preventDefault();
  const erro = validarFormulario();
  if (erro) return mostrarErroForm(erro);

  const dados = {
    nome: $('fNome').value.trim(),
    descricao: $('fDescricao').value.trim(),
    custoMoedas: Number($('fCusto').value),
    categoria: $('fCategoria').value,
    foto: $('fFoto').files[0] || null,
    ...extrairParametrosPolitica()
  };

  $('btnSalvar').disabled = true;
  try {
    if (editandoId) await window.vantagemService.atualizar(empresaId, editandoId, dados);
    else await window.vantagemService.criar(empresaId, dados);
    await fecharModal();
    await carregar();
  } catch (err) {
    mostrarErroForm(err instanceof TypeError ? 'Backend indisponível.' : err.message);
  } finally {
    $('btnSalvar').disabled = false;
  }
}

async function remover(id) {
  const v = vantagens.find(x => x.id === id);
  if (!v || !confirm(`Remover a vantagem "${v.nome}"? Resgates já realizados não serão afetados.`)) return;
  try {
    await window.vantagemService.remover(empresaId, id);
    await carregar();
  } catch (err) {
    alert(err.message);
  }
}

document.addEventListener('DOMContentLoaded', () => {
  const sessao = window.AppSession?.current?.read?.();
  const empresaDaSessao = sessao?.perfil === 'EMPRESA' ? sessao.id : null;
  empresaId = empresaDaSessao;
  if (!empresaId) {
    $('btnNova').style.display = 'none';
    $('vantErro').textContent = 'Empresa não informada. Acesse com ?empresaId=<id> na URL.';
    return mostrarSomente('erro');
  }

  $('btnNova').addEventListener('click', event => abrirModal(null, event.currentTarget));
  $('btnCancelar').addEventListener('click', fecharModal);
  $('fTipoPolitica').addEventListener('change', atualizarCamposPolitica);
  $('modalFundo').addEventListener('click', e => { if (e.target === $('modalFundo')) fecharModal(); });
  $('formVantagem').addEventListener('submit', salvar);

  $('fFoto').addEventListener('change', () => {
    const arquivo = $('fFoto').files[0];
    atualizarPrevia(arquivo ? URL.createObjectURL(arquivo) : null);
  });

  $('vantLista').addEventListener('click', e => {
    const btn = e.target.closest('button[data-acao]');
    if (!btn) return;
    const id = Number(btn.dataset.id);
    if (btn.dataset.acao === 'editar') abrirModal(vantagens.find(v => v.id === id), btn);
    else remover(id);
  });

  carregar();
});
