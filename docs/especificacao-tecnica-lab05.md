# Especificação Técnica — Funcionalidades Selecionadas (Lab 05 / Release 3)

Este documento apresenta a especificação técnica consolidada das **três funcionalidades selecionadas** pelo grupo no Lab 05, detalhando, para cada uma delas, **responsabilidades das classes**, **colaborações entre objetos**, **decisões de projeto** e **estratégias de integração com os módulos existentes** da arquitetura MVC do Sistema de Moeda Estudantil.

| Item | Funcionalidade | Padrão GoF | Pacote Principal |
|---|---|---|---|
| **2.2** | Políticas de Benefício (cálculo variável de descontos) | **Strategy** | `moedaEstudantil.beneficio` |
| **2.3** | Ciclo de Vida do Resgate de Vantagem | **State** | `moedaEstudantil.resgate` |
| **2.4** | Emissão de Cupons e Comprovantes de Resgate | **Factory Method** | `moedaEstudantil.service.documento` |

---

## 1. Funcionalidade 2.2 — Políticas de Benefício (**Strategy**)

### 1.1 Responsabilidades das Classes

| Classe / Interface | Papel | Responsabilidade |
|---|---|---|
| `TipoPoliticaBeneficio` | Enum | Identifica as políticas suportadas: `FIXO`, `PERCENTUAL`, `PROGRESSIVO`, `POR_PONTUACAO`. |
| `ParametrosPoliticaBeneficio` | `@Embeddable` | Armazena em `Vantagem` os parâmetros configuráveis da política (`valorDesconto`, `percentualPorResgate`, `percentualMaximo`, `pontuacaoMinima`). |
| `ContextoBeneficio` | Value Object (`record`) | Encapsula de forma imutável os dados necessários ao cálculo: `custoBase`, `parametros`, `saldoAluno`, `pontuacaoAluno` e `resgatesAnterioresAluno`. |
| `ResultadoBeneficio` | Value Object (`record`) | Representa a saída do algoritmo: `custoOriginal`, `custoFinal`, `desconto`, `tipoPolitica` e `descricaoAplicada` (constante `CUSTO_MINIMO_MOEDAS = 1`). |
| `PoliticaBeneficio` | **Strategy** (interface) | Define o contrato polimórfico `tipo()`, `validarParametros(parametros, custoBase)` e `calcular(contexto)`. |
| `BeneficioFixo` | **ConcreteStrategy** | Valida e aplica desconto fixo em moedas (`0 <= desconto < custoBase`). Valor `0` representa preço padrão sem desconto. |
| `BeneficioPercentual` | **ConcreteStrategy** | Valida (`1%` a `90%`) e aplica desconto percentual fixo sobre `custoBase`, arredondado com `Math.round`. |
| `BeneficioProgressivo` | **ConcreteStrategy** | Valida passo (`1%` a `50%`) e teto (`passo` a `90%`); calcula `min(percentualMaximo, resgatesAnteriores * percentualPorResgate)`. |
| `BeneficioPorPontuacao` | **ConcreteStrategy** | Valida `pontuacaoMinima > 0` e percentual (`1%` a `90%`); concede desconto se `pontuacaoAluno >= pontuacaoMinima`, senão mantém `custoBase` com mensagem informativa. |
| `CalculadoraBeneficio` | **Context** | Mantém `EnumMap<TipoPoliticaBeneficio, PoliticaBeneficio>` preenchido por injeção Spring (`List<PoliticaBeneficio>`) e expõe `resolver`, `validar` e `calcular` (por tipo ou por estratégia direta). |
| `StatusAplicacaoBeneficio` | Enum | Estados do ciclo de aplicação: `PENDENTE`, `CALCULADA`, `APLICADA`, `REJEITADA`. |
| `AplicacaoBeneficio` | `@Embeddable` | Controla transições válidas (`pendente()` → `registrarCalculo()` → `aplicar()` ou `rejeitar()`) e persiste o *snapshot* imutável no `ResgateVantagem`. |

### 1.2 Colaborações entre Objetos

1. **Cadastro e edição da vantagem (Empresa Parceira):**
   - `VantagemController` recebe os campos `multipart/form-data` (`tipoPolitica` e parâmetros opcionais), monta `ParametrosPoliticaBeneficio` e aciona `VantagemService`.
   - `VantagemService` delega a validação à `CalculadoraBeneficio.validar(tipo, params, custo)`, que resolve a `PoliticaBeneficio` no mapa e chama `validarParametros(...)` sem `if`/`switch`.
   - Validada a política, `VantagemService` persiste `Vantagem` via `VantagemRepository`.
2. **Prévia personalizada no catálogo (Aluno):**
   - `ResgateVantagemController.catalogo(alunoId)` delega a `ResgateVantagemService.catalogo(alunoId)`.
   - O serviço consulta uma única vez `TransacaoRepository.somarMoedasRecebidasPorAlunoId(alunoId)` e `countResgatesByAlunoId(alunoId)` (evitando consultas N+1).
   - Para cada `Vantagem` ativa, monta `ContextoBeneficio`, invoca `CalculadoraBeneficio.calcular(...)` e devolve `CatalogoVantagemDTO.Item` com `custoOriginal`, `custoMoedas` (custo final), `desconto`, `tipoPolitica` e `descricaoBeneficio`.
3. **Execução do resgate e gravação de *snapshot*:**
   - `ResgateVantagemService.resgatar(alunoId, vantagemId)` bloqueia a conta (`ContaRepository.findByUsuarioIdParaAtualizacao`), instancia `AplicacaoBeneficio.pendente()`, monta `ContextoBeneficio` e solicita `CalculadoraBeneficio.calcular(...)`.
   - Chama `aplicacao.registrarCalculo(resultado)` (`PENDENTE → CALCULADA`) e tenta debitar `resultado.custoFinal()` via `MovimentacaoSaldo.debitar(...)`.
   - Se o saldo for insuficiente, chama `aplicacao.rejeitar(motivo)` (`CALCULADA → REJEITADA`) e propaga `ResponseStatusException(400)` com rollback.
   - Se o débito for aceito, chama `aplicacao.aplicar()` (`CALCULADA → APLICADA`) e grava `aplicacao` em `ResgateVantagem`.

### 1.3 Decisões de Projeto

- **Eliminação de condicionais crescentes (OCP):** novas políticas exigem apenas criar uma nova classe `@Component implements PoliticaBeneficio`, automaticamente registrada no `EnumMap` da `CalculadoraBeneficio`.
- **Snapshot imutável no resgate:** `AplicacaoBeneficio` é incorporado em `ResgateVantagem`, garantindo que alterações futuras na política ou preço da `Vantagem` nunca modifiquem cupons, e-mails ou extratos anteriores.
- **Pontuação baseada em mérito acumulado:** `BeneficioPorPontuacao` usa a soma histórica de moedas recebidas de professores (`Envio` com `TipoTransacao.ENTRADA`), e não o saldo corrente, de modo que o aluno não perca elegibilidade por ter gasto moedas.
- **Piso mínimo de 1 moeda:** `Math.max(1, custoBase - descontoBruto)` impede custos negativos ou gratuitos, ajustando `desconto = custoBase - custoFinal`.
- **Rollback limpo para rejeições:** o estado `REJEITADA` é validado pela máquina de estados em memória e gera rollback da transação sem criar registros órfãos na tabela `transacao`.
- **Retrocompatibilidade:** registros antigos sem `tipo_politica` assumem `FIXO` com desconto `0`.

### 1.4 Estratégias de Integração com os Módulos Existentes

- **Model/Persistence:** colunas adicionadas diretamente em `Vantagem` (`tipo_politica`, `politica_*`) e em `ResgateVantagem`/tabela `transacao` (`beneficio_*`), além de 2 queries JPQL em `TransacaoRepository`.
- **Extrato (`ExtratoService`):** lê apenas `ResgateVantagem.getAplicacaoBeneficio()` para compor a descrição do resgate, sem recalcular pela política atual da `Vantagem`.
- **Notificações (`NotificacaoService` / `NotificacaoTemplates`):** recebe `ResultadoBeneficio` e inclui o custo final e a descrição aplicada no corpo dos e-mails enviados ao aluno e à empresa.
- **Frontend (`frontend/` e `src/main/resources/static/`):** `vantagens.html`/`vantagens.js`/`vantagens-api.js` exibem campos dinâmicos por política; `resgatar-vantagens.js` mostra preço original riscado, badge do desconto e comprovante no modal.

---

## 2. Funcionalidade 2.3 — Ciclo de Vida do Resgate (**State**)

### 2.1 Responsabilidades das Classes

| Classe / Interface | Papel | Responsabilidade |
|---|---|---|
| `StatusResgate` | Enum | Define os estados persistíveis do resgate: `SOLICITADO`, `AGUARDANDO_UTILIZACAO`, `CONFIRMADO`, `CANCELADO`, `EXPIRADO`. |
| `EventoResgate` | Enum | Define os eventos que disparam transições: `DOCUMENTO_EMITIDO`, `CONFIRMAR`, `CANCELAR`, `EXPIRAR`. |
| `EstadoResgate` | **State** (interface) | Declara `status()` e `transicionar(EventoResgate evento)`. |
| `EstadoSolicitado` | **ConcreteState** | Permite apenas `DOCUMENTO_EMITIDO → AGUARDANDO_UTILIZACAO`; rejeita demais eventos com HTTP `409 Conflict`. |
| `EstadoAguardandoUtilizacao` | **ConcreteState** | Permite `CONFIRMAR → CONFIRMADO`, `CANCELAR → CANCELADO` e `EXPIRAR → EXPIRADO`; rejeita demais eventos com `409`. |
| `EstadoTerminal` | **ConcreteState** | Implementação imutável reutilizada para `CONFIRMADO`, `CANCELADO` e `EXPIRADO`; bloqueia qualquer nova transição com `409 Conflict`. |
| `MaquinaEstadoResgate` | **Context** | Mapeia cada `StatusResgate` para sua instância `EstadoResgate` sem estado e executa `transicionar(atual, evento)`. |
| `EstadoResgateController` | Controller MVC | Expõe `GET /api/resgates/{resgateId}` (consulta) e `POST /api/empresas/{empresaId}/resgates/{resgateId}/confirmar` (confirmação pela empresa). |
| `ResgateVantagemController` | Controller MVC | Expõe `POST /api/alunos/{alunoId}/resgates/{resgateId}/cancelar` (cancelamento pelo aluno proprietário). |
| `EstadoResgateDTO` | DTO (`record`) | Projeta `resgateId`, `status`, `codigoCupom` e `dataValidadeDocumento`. |

### 2.2 Colaborações entre Objetos

1. **Emissão inicial:** `ResgateVantagem` é instanciado com `status = StatusResgate.SOLICITADO`. Após emitir o documento, `ResgateVantagemService` aciona `maquinaEstado.transicionar(SOLICITADO, DOCUMENTO_EMITIDO)` e grava `AGUARDANDO_UTILIZACAO`.
2. **Consulta, cancelamento e confirmação:**
   - `EstadoResgateController` (`consultar`, `confirmar`) e `ResgateVantagemController` (`cancelar`) delegam para `ResgateVantagemService`.
   - `ResgateVantagemService.buscarResgate(id)` obtém o registro com **bloqueio pessimista** (`TransacaoRepository.findResgateById` com `@Lock(PESSIMISTIC_WRITE)`), evitando confirmações/cancelamentos concorrentes.
   - Antes de qualquer retorno ou transição, `atualizarExpiracao(resgate)` verifica se `status == AGUARDANDO_UTILIZACAO` e `dataValidadeDocumento.before(new Date())`; em caso positivo, transita para `EXPIRADO` via `MaquinaEstadoResgate` e persiste.
   - O serviço valida autorização (`alunoId` no cancelamento; `empresaId` na confirmação — retornando `403 Forbidden` em caso de acesso indevido) e delega o evento à `MaquinaEstadoResgate.transicionar(...)`.

### 2.3 Decisões de Projeto

- **Classes State sem estado e fora do JPA:** apenas o enum `status_resgate` é persistido em `ResgateVantagem`, evitando herança JPA artificial e mantendo os objetos `EstadoResgate` reutilizáveis como singletons.
- **Expiração sob demanda (*lazy expiration*):** a validade é verificada transacionalmente antes de cada consulta ou tentativa de confirmação/cancelamento, dispensando agendador extra e impedindo o uso de cupons vencidos.
- **Controle de concorrência:** `@Lock(LockModeType.PESSIMISTIC_WRITE)` em `findResgateById` serializa tentativas simultâneas sobre o mesmo resgate.
- **Semântica HTTP clara:** `404` para resgate inexistente, `403` para usuário não autorizado e `409 Conflict` para transições inválidas ou em estados terminais.
- **Compatibilidade retroativa:** `ResgateVantagem.getStatus()` retorna `AGUARDANDO_UTILIZACAO` quando registros antigos possuírem `status_resgate` nulo.
- **Estorno no cancelamento:** uma transição válida para `CANCELADO` devolve o valor de `ResgateVantagem.quantidade` (custo efetivamente pago, incluindo o desconto original). A conta é bloqueada durante a atualização. O débito é preservado e uma `EstornoResgate` de entrada é gravada na mesma transação, com referência única ao resgate original. Estados terminais não permitem outro estorno; expiração não devolve moedas.

### 2.4 Estratégias de Integração com os Módulos Existentes

- **Model/Repository:** nova coluna `status_resgate` em `ResgateVantagem` e query bloqueante `findResgateById` em `TransacaoRepository`.
- **API REST:** `ResgateResultadoDTO` foi estendido com `resgateId` e `status`; novos endpoints foram adicionados sem quebrar `GET /api/alunos/{alunoId}/vantagens` nem `POST /api/alunos/{alunoId}/resgates/{vantagemId}`.
- **Integração com Factory Method (2.4):** a verificação de expiração consome diretamente `ResgateVantagem.dataValidadeDocumento`, definida no momento da emissão do documento.
- **Frontend:** `extrato.html` mostra número e status do resgate, consulta o estado atualizado e oferece **Cancelar e estornar moedas** enquanto aguarda utilização. Após cancelar, recarrega o saldo e os lançamentos. O painel da empresa oferece **Confirmar Resgates**, que abre `empresa.html#resgatesEmpresa`: a empresa informa o número mostrado no extrato do aluno, consulta o cupom e confirma a entrega. As telas consomem os três endpoints de State por `estado-resgate-api.js` e exibem erros de autorização ou conflito retornados pelo backend.

---

## 3. Funcionalidade 2.4 — Emissão de Documentos de Resgate (**Factory Method**)

### 3.1 Responsabilidades das Classes

| Classe / Interface | Papel | Responsabilidade |
|---|---|---|
| `CategoriaVantagem` | Enum | Classifica a vantagem em `RESTAURANTE`, `MENSALIDADE` ou `PRODUTO`. |
| `TipoDocumentoResgate` | Enum | Identifica o produto gerado: `CUPOM_RESTAURANTE`, `COMPROVANTE_MENSALIDADE`, `VOUCHER_PRODUTO`. |
| `ContextoDocumentoResgate` | Value Object (`record`) | Carrega dados imutáveis para emissão: `resgateId`, `emissao`, `validade`, `alunoNome`, `vantagemNome`, `empresaNome` e `beneficio`. |
| `DocumentoResgate` | **Product** (interface) | Contrato comum de todos os documentos: `codigo()`, `resgateId()`, `tipo()`, `emissao()`, `validade()`, `titulo()` e `conteudo()`. |
| `CupomRestaurante` | **ConcreteProduct** | Documento de restaurante com código, desconto/benefício e instruções de apresentação no estabelecimento. |
| `ComprovanteMensalidade` | **ConcreteProduct** | Comprovante para abatimento de mensalidade com identificação do aluno e valor do benefício. |
| `VoucherProduto` | **ConcreteProduct** | Voucher de retirada com identificação do produto e instruções de retirada na empresa parceira. |
| `EmissorDocumentoResgate` | **Creator** (classe abstrata) | Executa o fluxo comum em `emitir(contexto)` (valida contexto, gera código único `DOC-XXXXXXXX`) e delega a instanciação ao Factory Method `criarDocumento(contexto, codigo)`. |
| `EmissorCupomRestaurante`, `EmissorComprovanteMensalidade`, `EmissorVoucherProduto` | **ConcreteCreators** | Associam-se à sua `CategoriaVantagem` e implementam `criarDocumento(...)` instanciando o produto concreto correspondente. |
| `SeletorEmissorDocumento` | Registry | Indexa os `EmissorDocumentoResgate` injetados pelo Spring em `EnumMap<CategoriaVantagem, EmissorDocumentoResgate>` e resolve o emissor sem `if`/`switch`. |

### 3.2 Colaborações entre Objetos

1. **Classificação na origem (Empresa):** `VantagemController` e `VantagemService` validam e gravam `categoria` (`CategoriaVantagem`) na entidade `Vantagem`.
2. **Emissão no resgate:**
   - Após debitar o saldo e salvar o `ResgateVantagem` preliminar (obtendo `resgate.getId()` na mesma transação), `ResgateVantagemService` define `validade = emissao + 30 dias` e monta `ContextoDocumentoResgate` usando `resultado.descricaoAplicada()` (produzido pela Strategy 2.2).
   - Chama `seletorEmissor.selecionar(vantagem.getCategoria()).emitir(contextoDocumento)`.
   - `EmissorDocumentoResgate.emitir(...)` valida obrigatoriedade dos campos e `validade.after(emissao)`, gera o código único e chama o Factory Method `criarDocumento(contexto, codigo)`.
   - `ResgateVantagemService` persiste o snapshot do `DocumentoResgate` em `ResgateVantagem` (`codigoCupom`, `tipoDocumento`, `dataValidadeDocumento`, `tituloDocumento`, `conteudoDocumento`) e envia `documento` ao `NotificacaoService`.

### 3.3 Decisões de Projeto

- **Factory Method em vez de `switch` ou Abstract Factory:** a variação está na criação de produtos individuais com mesma interface (`DocumentoResgate`), sem necessidade de famílias de produtos relacionados.
- **Snapshot documental na tabela existente:** evita criar tabelas por tipo de documento e impede que edições futuras na vantagem ou na empresa alterem comprovantes já emitidos.
- **Código único e integridade transacional:** `codigo_cupom` possui restrição `unique = true`; qualquer falha na emissão dispara rollback integral do débito, do resgate preliminar e do agendamento de e-mails.
- **Regra definida no servidor:** a categoria vem da `Vantagem`, impedindo que o cliente manipule o tipo de documento no endpoint de resgate.
- **Retrocompatibilidade:** vantagens antigas sem categoria são tratadas como `PRODUTO`.

### 3.4 Estratégias de Integração com os Módulos Existentes

- **Gestão de Vantagens (`VantagemController` / `VantagemService` / `VantagemDTO`):** inclui seleção e persistência de `categoria`.
- **Notificações (`NotificacaoService` / `NotificacaoTemplates`):** consome `DocumentoResgate` (título, código, validade e conteúdo) mantendo intacta a fila persistente `EmailPendente` (outbox) e os provedores SMTP/Resend.
- **Extrato (`ExtratoService`) e Frontend:** exibem tipo, validade, título e conteúdo do documento diretamente a partir do snapshot salvo em `ResgateVantagem` e retornado em `ResgateResultadoDTO`.

---

## 4. Colaboração Integrada dos Três Padrões no Fluxo de Resgate

Dentro de uma única transação `@Transactional` em `ResgateVantagemService.resgatar(alunoId, vantagemId)`, os três padrões cooperam de forma desacoplada:

1. **Strategy (2.2):** `CalculadoraBeneficio` escolhe a `PoliticaBeneficio` da vantagem, calcula `ResultadoBeneficio` e `AplicacaoBeneficio` registra `PENDENTE → CALCULADA → APLICADA` (ou `REJEITADA` em saldo insuficiente), gravando o snapshot de desconto.
2. **Factory Method (2.4):** com o `resgateId` gerado e a descrição do benefício calculado, `SeletorEmissorDocumento` seleciona o `EmissorDocumentoResgate` pela `CategoriaVantagem`, emite o `DocumentoResgate` concreto e grava seu snapshot em `ResgateVantagem`.
3. **State (2.3):** `MaquinaEstadoResgate` transita o resgate de `SOLICITADO` para `AGUARDANDO_UTILIZACAO` (`EventoResgate.DOCUMENTO_EMITIDO`), habilitando as operações futuras de consulta/expiração, cancelamento pelo aluno e confirmação pela empresa.
4. **Módulos transversais:** `NotificacaoService` agenda os e-mails no outbox `EmailPendente` com o custo final (Strategy) e o documento emitido (Factory Method), enquanto `ExtratoService` lê os snapshots persistidos sem acoplamento às regras vigentes da vantagem.
