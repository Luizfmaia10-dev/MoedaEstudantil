const fs = require('fs');
const path = require('path');
const sharp = require('sharp');
const PptxGenJS = require('pptxgenjs');
const JSZip = require('jszip');
const { PDFDocument } = require('pdf-lib');
const { GIFEncoder, quantize, applyPalette } = require('gifenc');

const ROOT = path.resolve(__dirname, '..');
const OUT = path.join(ROOT, 'Artefatos', 'apresentacao-lab05');
const RENDERS = path.join(OUT, 'renders');
const ASSETS = path.join(OUT, 'assets');
fs.mkdirSync(RENDERS, { recursive: true });

const W = 1600, H = 900;
const C = {
  dark: '#05120E', panel: '#0A1F18', panel2: '#0F2B21', ink: '#EBF6EF',
  muted: '#97B1A3', line: '#325344', lime: '#B7FF43', green: '#52D67B',
  cyan: '#41DACA', yellow: '#FFCC5C', coral: '#FF7069', white: '#FFFFFF'
};

const esc = (s) => String(s).replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&apos;'}[c]));
const lines = (txt, x, y, size, color=C.ink, weight=400, gap=1.18, anchor='start', family='Aptos, Arial') => {
  const arr = String(txt).split('\n');
  return `<text x="${x}" y="${y}" fill="${color}" font-family="${family}" font-size="${size}" font-weight="${weight}" text-anchor="${anchor}">${arr.map((l,i)=>`<tspan x="${x}" dy="${i?size*gap:0}">${esc(l)}</tspan>`).join('')}</text>`;
};
const rect = (x,y,w,h,fill=C.panel,stroke=C.line,sw=2,r=22,opacity=1) => `<rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${r}" fill="${fill}" fill-opacity="${opacity}" stroke="${stroke}" stroke-width="${sw}"/>`;
const circle = (x,y,r,fill,stroke='none',sw=0) => `<circle cx="${x}" cy="${y}" r="${r}" fill="${fill}" stroke="${stroke}" stroke-width="${sw}"/>`;
const line = (x1,y1,x2,y2,color=C.line,sw=4,arrow=false,dash='') => `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" stroke="${color}" stroke-width="${sw}" ${dash?`stroke-dasharray="${dash}"`:''} ${arrow?'marker-end="url(#arrow)"':''}/>`;
const pill = (text,x,y,w,color=C.lime,fill=C.panel2) => `${rect(x,y,w,42,fill,fill,0,18)}${lines(text,x+w/2,y+27,17,color,700,1,'middle')}`;
const svgData = (file) => {
  const p = path.join(ASSETS, file);
  return fs.existsSync(p) ? `data:image/svg+xml;base64,${fs.readFileSync(p).toString('base64')}` : '';
};
const icon = (file,x,y,w,h,label='') => {
  const src = svgData(file);
  return src ? `<image href="${src}" x="${x}" y="${y}" width="${w}" height="${h}" preserveAspectRatio="xMidYMid meet"/>` : `${circle(x+w/2,y+h/2,Math.min(w,h)/2,C.panel2,C.line,2)}${lines(label,x+w/2,y+h*.62,h*.28,C.ink,700,1,'middle')}`;
};
const defs = `<defs><marker id="arrow" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto"><path d="M0,0 L12,6 L0,12 Z" fill="context-stroke"/></marker><filter id="glow"><feGaussianBlur stdDeviation="8" result="b"/><feMerge><feMergeNode in="b"/><feMergeNode in="SourceGraphic"/></feMerge></filter><linearGradient id="coin" x1="0" x2="1"><stop offset="0" stop-color="#B7FF43"/><stop offset="1" stop-color="#41DACA"/></linearGradient></defs>`;
const base = (n, kicker, title, subtitle='') => `${rect(0,0,W,H,C.dark,C.dark,0,0)}${circle(1510,20,150,C.panel2,'none',0)}${circle(-30,860,125,C.panel2,'none',0)}${lines(kicker.toUpperCase(),90,74,18,C.lime,700)}${lines(title,90,132,47,C.ink,700)}${subtitle?lines(subtitle,92,185,22,C.muted,400):''}${lines('LAB 05  |  RELEASE 3',90,858,14,C.muted,700)}${lines(String(n).padStart(2,'0'),1510,858,14,C.muted,700,1,'middle')}`;
const wrap = (text, max) => {
  const words = text.split(' '), out=[]; let cur='';
  for (const w of words) { if ((cur+' '+w).trim().length>max) { out.push(cur); cur=w; } else cur=(cur+' '+w).trim(); }
  if(cur) out.push(cur); return out.join('\n');
};
const card = ({x,y,w,h,accent,title,body,tag,mark}) => `${rect(x,y,w,h,C.panel,C.line,2,24)}<rect x="${x}" y="${y}" width="8" height="${h}" rx="4" fill="${accent}"/>${circle(x+62,y+62,32,C.panel2)}${lines(mark,x+62,y+71,22,accent,700,1,'middle')}${lines(tag.toUpperCase(),x+112,y+49,14,accent,700)}${lines(title,x+34,y+138,30,C.ink,700)}${lines(wrap(body,31),x+34,y+184,19,C.muted,400,1.28)}`;
const doc = (body) => `<svg xmlns="http://www.w3.org/2000/svg" width="${W}" height="${H}" viewBox="0 0 ${W} ${H}">${defs}${body}</svg>`;

const notes = [
  'ABERTURA — 25 s\nApresente a Release 3 como evolução arquitetural do fluxo de resgate. O objetivo não foi apenas adicionar telas, mas criar pontos de extensão claros para regras, estados e documentos.\n\nFonte: LABDESENV_5 (2).pdf; docs/especificacao-tecnica-lab05.md.',
  'PROBLEMA — 40 s\nMostre que são três eixos de mudança diferentes. Colocá-los em condicionais no mesmo serviço tornaria o fluxo frágil e difícil de testar.\n\nFonte: LABDESENV_5 (2).pdf.',
  'SOLUÇÃO — 40 s\nExplique a correspondência direta entre problema e padrão. Cada padrão elimina uma fonte específica de condicionais crescentes.\n\nFonte: docs/especificacao-tecnica-lab05.md.',
  'STRATEGY — 50 s\nA CalculadoraBeneficio recebe as implementações por injeção Spring e as indexa por tipo. O resgate salva um snapshot imutável.\n\nClasses: PoliticaBeneficio, quatro estratégias, CalculadoraBeneficio e AplicacaoBeneficio.',
  'STATE — 50 s\nO status é persistido como enum, mas as regras ficam nas classes de estado. Estados terminais bloqueiam novos eventos com HTTP 409.\n\nFonte: EstadoResgate, MaquinaEstadoResgate e ResgateVantagemService.',
  'FACTORY METHOD — 50 s\nEmissorDocumentoResgate concentra validação e geração do código. O método de fábrica é sobrescrito por três creators e resolvido por categoria.\n\nFonte: docs/especificacao-tecnica-lab05.md.',
  'FLUXO — 55 s\nPercorra da esquerda para a direita. Strategy calcula; o saldo é debitado; Factory emite; State libera utilização. Tudo ocorre na mesma transação.',
  'MVC — 45 s\nOs padrões não substituem o MVC. Eles entram na camada de domínio/serviço como mecanismos de variação. Controllers continuam finos e repositórios persistem.',
  'ANTES E DEPOIS — 45 s\nCompare a versão anterior, fixa, com a versão atual: interfaces, implementações, registries e snapshots persistidos.\n\nFonte: diagrama-classes-v2.pdf e diagrama-classes-v3.md.',
  'IMPLANTAÇÃO — 60 s\nO navegador consome o Spring Boot por HTTP. A aplicação usa MySQL, sistema de arquivos, SMTP/Resend e Ollama opcional com fallback local.\n\nÍcones: Simple Icons. Fonte: lab05-modelos-atualizados.md.',
  'VALIDAÇÃO — 50 s\nDemonstre: empresa configura a política/categoria; aluno resgata; empresa confirma ou aluno cancela. Os totais são da última execução completa na branch lab5.',
  'FECHAMENTO — 25 s\nRetome extensibilidade, segurança no ciclo de vida e rastreabilidade pelos snapshots. Abra para perguntas.'
];

const slides = [];

slides.push(doc(`${rect(0,0,W,H,C.dark,C.dark,0,0)}${pill('PUC MINAS  •  LABORATÓRIO DE DESENVOLVIMENTO',92,82,560)}${lines('Sistema de',92,270,63,C.ink,700)}${lines('Moeda Estudantil',92,355,78,C.lime,700)}${lines('Release 3',95,430,28,C.cyan,700)}${lines('Strategy  ·  State  ·  Factory Method',95,490,30,C.ink,400)}${lines(wrap('Uma arquitetura extensível para benefícios, resgates e documentos.',42),95,565,24,C.muted,400,1.35)}${line(905,540,1460,540,C.line,7,false,'15 12')}${[960,1140,1320].map((x,i)=>`${rect(x,290,80,345,C.panel,C.line,4,20)}${rect(x+13,310,54,305,C.dark,C.dark,0,15)}${lines(['S','St','F'][i],x+40,474,30,[C.lime,C.cyan,C.yellow][i],700,1,'middle')}`).join('')}${circle(865,540,58,'url(#coin)',C.white,3)}${circle(865,540,42,C.panel2)}${lines('M',865,555,35,C.lime,700,1,'middle')}${lines('LAB 05  |  RELEASE 3',92,858,14,C.muted,700)}`));

slides.push(doc(`${base(2,'01  •  O DESAFIO','Um resgate concentrava três mudanças independentes','Cada nova regra aumentava o acoplamento do fluxo principal.')}${card({x:90,y:270,w:430,h:410,accent:C.lime,title:'Como calcular?',body:'Desconto fixo, percentual, progressivo ou condicionado à pontuação.',tag:'Regra variável',mark:'ƒ'})}${card({x:585,y:270,w:430,h:410,accent:C.cyan,title:'O que pode acontecer?',body:'Confirmar, cancelar, expirar e bloquear transições inválidas.',tag:'Ciclo de vida',mark:'↻'})}${card({x:1080,y:270,w:430,h:410,accent:C.yellow,title:'Qual documento emitir?',body:'Cupom, comprovante ou voucher conforme a categoria.',tag:'Saída polimórfica',mark:'◇'})}${line(520,475,585,475,C.line,4,true)}${line(1015,475,1080,475,C.line,4,true)}`));

slides.push(doc(`${base(3,'02  •  A DECISÃO','Cada mudança ganhou um ponto de extensão','Três padrões GoF aplicados exatamente ao problema que resolvem.')}${[
  [110,'01','Strategy','Troca o algoritmo de benefício','PoliticaBeneficio',C.lime],
  [585,'02','State','Encapsula regras por estado','EstadoResgate',C.cyan],
  [1060,'03','Factory Method','Cria o documento adequado','EmissorDocumentoResgate',C.yellow]
].map(([x,n,t,d,k,c])=>`${rect(x,285,420,390,C.panel,C.line,2,28)}${lines(n,x+35,350,42,c,700)}${lines(t,x+35,430,36,C.ink,700)}${lines(d,x+35,495,21,C.muted,400)}${pill(k,x+35,585,350,c,C.panel2)}`).join('')}`));

slides.push(doc(`${base(4,'03  •  STRATEGY','A regra muda sem alterar o fluxo de resgate','A calculadora resolve a estratégia registrada pelo Spring e persiste o resultado aplicado.')}${rect(600,335,400,180,C.panel2,C.lime,4,28)}${lines('CalculadoraBeneficio',800,415,31,C.ink,700,1,'middle')}${lines('Context',800,465,17,C.lime,700,1,'middle')}${[
  [100,285,'Fixo',C.lime],[100,540,'Percentual',C.green],[1100,285,'Progressivo',C.cyan],[1100,540,'Por pontuação',C.yellow]
].map(([x,y,t,c])=>`${rect(x,y,350,130,C.panel,c,2,22)}${lines(t,x+30,y+58,27,C.ink,700)}${lines('PoliticaBeneficio',x+30,y+96,15,c,700)}${line(x<500?450:1100,y+65,x<500?600:1000,425,c,4,true)}`).join('')}${line(800,515,800,615,C.cyan,4,true)}${rect(520,615,560,120,C.dark,C.line,2,22)}${lines('SNAPSHOT  •  AplicacaoBeneficio',800,660,17,C.cyan,700,1,'middle')}${lines('custo original  +  desconto  +  custo final',800,705,20,C.ink,400,1,'middle')}`));

slides.push(doc(`${base(5,'04  •  STATE','O ciclo de vida impede transições inválidas','Somente AGUARDANDO_UTILIZACAO aceita confirmar, cancelar ou expirar.')}${rect(110,400,260,110,C.panel,C.lime,4,22)}${lines('SOLICITADO',240,468,24,C.ink,700,1,'middle')}${rect(510,370,390,150,C.panel,C.cyan,4,22)}${lines('AGUARDANDO',705,430,23,C.ink,700,1,'middle')}${lines('UTILIZAÇÃO',705,472,23,C.ink,700,1,'middle')}${line(370,455,510,440,C.lime,4,true)}${lines('DOCUMENTO_EMITIDO',440,405,13,C.lime,700,1,'middle')}${[
  [1110,280,'CONFIRMADO',C.green,'CONFIRMAR'],[1110,430,'CANCELADO',C.coral,'CANCELAR'],[1110,580,'EXPIRADO',C.yellow,'EXPIRAR']
].map(([x,y,t,c,e])=>`${rect(x,y,330,100,C.panel,c,3,20)}${lines(t,x+165,y+62,22,C.ink,700,1,'middle')}${line(900,445,x,y+50,c,4,true)}${lines(e,1010,(y+445)/2,13,c,700,1,'middle')}`).join('')}${pill('HTTP 409 para evento inválido',535,675,340,C.coral,C.panel2)}`));

slides.push(doc(`${base(6,'05  •  FACTORY METHOD','A categoria escolhe o documento correto','O fluxo comum gera o código; cada creator instancia um produto concreto.')}${rect(90,310,410,330,C.panel2,C.yellow,4,26)}${lines('EmissorDocumentoResgate',295,395,29,C.ink,700,1,'middle')}${pill('emitir(contexto)',150,455,290,C.yellow,C.dark)}${lines('criarDocumento(…)',295,555,20,C.muted,400,1,'middle')}${[
  [630,270,'RESTAURANTE','EmissorCupom','CupomRestaurante',C.lime,'☕'],
  [630,440,'MENSALIDADE','EmissorComprovante','ComprovanteMensalidade',C.cyan,'A'],
  [630,610,'PRODUTO','EmissorVoucher','VoucherProduto',C.yellow,'□']
].map(([x,y,cat,emit,prod,c,m])=>`${line(500,475,x,y+65,c,4,true)}${rect(x,y,830,130,C.panel,c,2,22)}${circle(x+70,y+65,38,C.panel2)}${lines(m,x+70,y+76,25,c,700,1,'middle')}${lines(cat,x+135,y+40,14,c,700)}${lines(emit,x+135,y+84,24,C.ink,700)}${lines('cria',x+470,y+78,16,C.muted,400)}${lines(prod,x+555,y+82,21,C.ink,700)}`).join('')}`));

slides.push(doc(`${base(7,'06  •  FLUXO INTEGRADO','Os três padrões cooperam na mesma transação','O resgate só termina quando regra, documento e estado estão consistentes.')}${[
  [70,'01','Solicitar','Aluno escolhe\na vantagem',C.ink],[375,'02','Calcular','Strategy aplica\no benefício',C.lime],[680,'03','Debitar','Conta bloqueada',C.cyan],[985,'04','Emitir','Factory cria\no documento',C.yellow],[1290,'05','Ativar','State libera\na utilização',C.green]
].map(([x,n,t,d,c],i)=>`${rect(x,325,240,280,C.panel,C.line,2,24)}${circle(x+120,395,42,c)}${lines(n,x+120,407,20,C.dark,700,1,'middle')}${lines(t,x+120,485,27,C.ink,700,1,'middle')}${lines(d,x+120,540,18,C.muted,400,1.25,'middle')}${i<4?line(x+240,465,x+300,465,C.line,4,true):''}`).join('')}${pill('@Transactional  •  rollback integral em qualquer falha',520,690,560,C.coral,C.panel2)}`));

slides.push(doc(`${base(8,'07  •  INTEGRAÇÃO MVC','Os padrões entram no domínio sem quebrar as camadas','Controllers expõem; Services orquestram; Repositories persistem snapshots.')}${[
 [260,'CONTROLLER','VantagemController  •  ResgateVantagemController  •  EstadoResgateController',C.cyan],
 [370,'SERVICE','VantagemService  •  ResgateVantagemService  •  ExtratoService',C.lime],
 [480,'PADRÕES GoF','CalculadoraBeneficio  •  MaquinaEstadoResgate  •  SeletorEmissorDocumento',C.yellow],
 [590,'REPOSITORY + MODEL','ContaRepository  •  TransacaoRepository  •  ResgateVantagem',C.green]
].map(([y,n,it,c],i)=>`${rect(125,y,1350,78,C.panel,c,2,18)}${lines(n,165,y+49,18,c,700)}${lines(it,460,y+49,20,C.ink,400)}${i<3?line(800,y+78,800,y+108,C.line,4,true):''}`).join('')}`));

slides.push(doc(`${base(9,'08  •  EVOLUÇÃO DO MODELO','O diagrama agora reflete o código executável','A Release 3 substitui regras fixas por contratos explícitos e snapshots auditáveis.')}${pill('ANTES  •  v2',120,265,220,C.coral,C.panel2)}${rect(120,330,570,370,C.panel,C.coral,2,25)}${lines('ResgateVantagem',405,395,34,C.ink,700,1,'middle')}${lines('•  custo fixo\n•  código genérico\n•  sem ciclo de vida\n•  regras concentradas',205,480,24,C.muted,400,1.55)}${line(720,520,875,520,C.lime,7,true)}${pill('DEPOIS  •  lab5',910,265,250,C.lime,C.panel2)}${rect(910,330,570,370,C.panel,C.lime,2,25)}${lines('Contratos + snapshots',1195,395,34,C.ink,700,1,'middle')}${pill('Strategy',965,455,140,C.lime,C.panel2)}${pill('State',1125,455,120,C.cyan,C.panel2)}${pill('Factory',1265,455,140,C.yellow,C.panel2)}${lines('✓  extensível\n✓  transacional\n✓  rastreável\n✓  alinhado ao MVC',1010,565,23,C.ink,400,1.45)}`));

slides.push(doc(`${base(10,'09  •  IMPLANTAÇÃO','Do navegador aos serviços externos','Comunicações e runtimes representados conforme a configuração real do projeto.')}${rect(70,330,250,270,C.panel,C.line,2,24)}${icon('googlechrome.svg',140,365,110,110,'WEB')}${lines('Navegador',195,525,26,C.ink,700,1,'middle')}${lines('HTML  •  CSS  •  JS',195,565,16,C.muted,400,1,'middle')}${line(320,465,445,465,C.cyan,4,true)}${lines('HTTP / HTTPS',382,425,13,C.cyan,700,1,'middle')}${rect(445,270,500,390,C.panel2,C.lime,4,28)}${icon('springboot.svg',540,325,105,105,'S')}${icon('openjdk.svg',700,325,105,105,'J')}${lines('Spring Boot + Java',695,505,34,C.ink,700,1,'middle')}${lines('MVC  •  JPA  •  Schedulers',695,555,18,C.muted,400,1,'middle')}${pill('porta 8080',590,590,210,C.lime,C.dark)}${[
 [1065,240,'mysql.svg','MySQL 8+','JDBC :3306','#4479A1','DB'],
 [1065,420,'resend.svg','E-mail','SMTP / Resend',C.cyan,'@'],
 [1065,600,'ollama.svg','Ollama','HTTP :11434',C.yellow,'AI']
].map(([x,y,f,n,p,c,fb])=>`${line(945,465,x,y+70,c,4,true)}${rect(x,y,430,140,C.panel,c,2,22)}${icon(f,x+28,y+30,80,80,fb)}${lines(n,x+145,y+58,27,C.ink,700)}${lines(p,x+145,y+98,17,C.muted,400)}`).join('')}`));

slides.push(doc(`${base(11,'10  •  VALIDAÇÃO','Modelo, código e comportamento foram verificados juntos','Testes automatizados cobrem regras; a demo percorre o fluxo ponta a ponta.')}${[
 [100,'165','testes Java',C.lime],[585,'95','testes JavaScript',C.cyan],[1070,'10','diagramas Mermaid',C.yellow]
].map(([x,n,l,c])=>`${rect(x,285,430,230,C.panel,c,2,26)}${lines(n,x+215,395,70,c,700,1,'middle')}${lines(l,x+215,460,23,C.ink,700,1,'middle')}`).join('')}${pill('ROTEIRO DA DEMO',100,610,260,C.ink,C.panel2)}${lines('1  Empresa configura a vantagem',100,690,20,C.ink,700)}${lines('2  Aluno resgata e recebe o documento',570,690,20,C.ink,700)}${lines('3  Empresa confirma ou aluno cancela',1100,690,20,C.ink,700)}`));

slides.push(doc(`${rect(0,0,W,H,C.dark,C.dark,0,0)}${pill('RESULTADO',92,90,165,C.lime,C.panel2)}${lines('O resgate ficou',92,300,62,C.ink,700)}${lines('extensível, seguro e rastreável.',92,390,72,C.lime,700)}${[
 [95,'EXTENSÍVEL','Novas regras e documentos\nentram por contrato.',C.lime],
 [565,'SEGURO','Transições e concorrência\nsão controladas.',C.cyan],
 [1035,'RASTREÁVEL','Snapshots preservam\no histórico aplicado.',C.yellow]
].map(([x,t,d,c])=>`${rect(x,535,400,180,C.panel,c,2,24)}${lines(t,x+32,590,18,c,700)}${lines(d,x+32,645,21,C.ink,400,1.3)}`).join('')}${lines('Perguntas?',92,810,28,C.ink,700)}${pill('branch  lab5',1280,770,220,C.lime,C.panel2)}`));

async function makeGif(file, width=640, height=42, color=[183,255,67]) {
  const enc = GIFEncoder();
  for (let f=0; f<36; f++) {
    const rgba = new Uint8Array(width*height*4);
    for (let p=0;p<width*height;p++) { rgba[p*4]=5; rgba[p*4+1]=18; rgba[p*4+2]=14; rgba[p*4+3]=255; }
    const cx = 14 + (width-28)*(f/35), cy=height/2;
    for (let y=0;y<height;y++) for (let x=0;x<width;x++) {
      const d=Math.hypot(x-cx,y-cy); if(d<11){ const i=(y*width+x)*4; rgba[i]=color[0];rgba[i+1]=color[1];rgba[i+2]=color[2]; }
    }
    const palette=quantize(rgba,64); const index=applyPalette(rgba,palette);
    enc.writeFrame(index,width,height,{palette,delay:55,repeat:0});
  }
  enc.finish(); fs.writeFileSync(file, Buffer.from(enc.bytes()));
}

async function addTransitions(pptxPath) {
  const zip = await JSZip.loadAsync(fs.readFileSync(pptxPath));
  for (let i=1;i<=slides.length;i++) {
    const name=`ppt/slides/slide${i}.xml`; let xml=await zip.file(name).async('string');
    if (!xml.includes('<p:transition')) xml=xml.replace('</p:sld>', '<p:transition spd="med" advClick="1"><p:fade/></p:transition></p:sld>');
    zip.file(name,xml);
  }
  fs.writeFileSync(pptxPath, await zip.generateAsync({type:'nodebuffer'}));
}

async function main() {
  const pngs=[];
  for (let i=0;i<slides.length;i++) {
    const p=path.join(RENDERS,`slide-${String(i+1).padStart(2,'0')}.png`);
    await sharp(Buffer.from(slides[i])).png().toFile(p); pngs.push(p);
  }
  const gif=path.join(OUT,'fluxo-animado.gif'); await makeGif(gif);
  const pptx=new PptxGenJS(); pptx.layout='LAYOUT_WIDE'; pptx.author='Equipe Moeda Estudantil'; pptx.subject='Lab 05 — Strategy, State e Factory Method'; pptx.title='Sistema de Moeda Estudantil — Release 3'; pptx.company='PUC Minas'; pptx.lang='pt-BR';
  for (let i=0;i<pngs.length;i++) {
    const s=pptx.addSlide(); s.background={color:'05120E'}; s.addImage({path:pngs[i],x:0,y:0,w:13.333,h:7.5});
    if ([0,6,9].includes(i)) s.addImage({path:gif,x:i===0?7.55:i===6?0.85:7.9,y:i===0?4.32:i===6?6.03:6.72,w:i===6?11.65:4.25,h:0.28,transparency:0});
    if (typeof s.addNotes==='function') s.addNotes(notes[i]);
  }
  const pptxPath=path.join(OUT,'Sistema-Moeda-Estudantil-Lab05.pptx'); await pptx.writeFile({fileName:pptxPath}); await addTransitions(pptxPath);
  const pdf=await PDFDocument.create();
  for(const p of pngs){ const img=await pdf.embedPng(fs.readFileSync(p)); const page=pdf.addPage([960,540]); page.drawImage(img,{x:0,y:0,width:960,height:540}); }
  const pdfPath=path.join(OUT,'Sistema-Moeda-Estudantil-Lab05.pdf'); fs.writeFileSync(pdfPath,await pdf.save());
  console.log(`PPTX=${pptxPath}`); console.log(`PDF=${pdfPath}`); console.log(`RENDERS=${RENDERS}`);
}

main().catch(e=>{console.error(e);process.exit(1)});
