# Diagrama de Classes Atualizado (v3) — Domínio, MVC e Padrões GoF

Este documento atualiza o diagrama de classes das releases anteriores (`diagrama-classes-v2.pdf`) incorporando integralmente a evolução arquitetural da branch `lab5`: separação explícita em camadas **MVC** (`Controller` → `Service` → `Repository` → `Model`) e integração dos três padrões **GoF** adotados pela equipe:

- **2.2 — Strategy (`moedaEstudantil.beneficio`):** políticas variáveis de desconto em vantagens com *snapshot* imutável no resgate.
- **2.3 — State (`moedaEstudantil.resgate`):** ciclo de vida e regras de transição de `ResgateVantagem`.
- **2.4 — Factory Method (`moedaEstudantil.service.documento`):** emissão polimórfica de documentos de resgate por categoria da vantagem.

---

## 1. Diagrama de Classes Consolidado — Domínio Evoluído + Integração MVC + Padrões GoF

```mermaid
classDiagram
    direction TB

    %% =========================================================
    %% CAMADA MODEL — DOMINIO PRINCIPAL (Evolucao do v2)
    %% =========================================================
    class Usuario {
        <<abstract>>
        -Long id
        -String email
        -String senha
    }
    class Instituicao {
        -Long id
        -String nome
    }
    class Aluno {
        -String nome
        -String cpf
        -String rg
        -String endereco
        -String curso
    }
    class Professor {
        -String nome
        -String cpf
        -String departamento
        -String criteriosTransferencia
    }
    class EmpresaParceira {
        -String nome
        -String cnpj
    }
    class Conta {
        -Long id
        -Integer saldoCorrente
    }
    class TransacaoGeral {
        <<abstract>>
        -Long id
        -Date dataHora
        -Integer quantidade
        -TipoTransacao tipoMovimentacao
    }
    class TipoTransacao {
        <<enumeration>>
        ENTRADA
        SAIDA
    }
    class Envio {
        -String motivo
    }
    class TransferenciaEntreAlunos
    class SolicitacaoTransferencia {
        -Long id
        -Date dataSolicitacao
        -Date dataAvaliacao
        -Integer quantidade
        -StatusSolicitacaoTransferencia status
        -String justificativa
        -String observacaoAvaliador
    }
    class StatusSolicitacaoTransferencia {
        <<enumeration>>
        PENDENTE
        APROVADA
        RECUSADA
        CANCELADA
    }
    class Vantagem {
        -Long id
        -String nome
        -String descricao
        -String fotoUrl
        -Integer custoMoedas
        -Boolean ativa
        -CategoriaVantagem categoria
        -TipoPoliticaBeneficio tipoPolitica
        -ParametrosPoliticaBeneficio parametrosPolitica
    }
    class ResgateVantagem {
        -StatusResgate status
        -String codigoCupom
        -TipoDocumentoResgate tipoDocumento
        -Date dataValidadeDocumento
        -String tituloDocumento
        -String conteudoDocumento
        -AplicacaoBeneficio aplicacaoBeneficio
    }
    class CreditoSemestralProfessor {
        -Long id
        -int ano
        -int semestre
        -int quantidade
        -Date dataCredito
    }
    class EmailPendente {
        -Long id
        -String destinatario
        -String assunto
        -String texto
        -Status status
        -int tentativas
    }

    %% Heranca e associacoes do dominio
    Usuario <|-- Aluno
    Usuario <|-- Professor
    Usuario <|-- EmpresaParceira
    Usuario "1" -- "1" Conta : possui

    Instituicao "1" -- "0..*" Aluno : vincula
    Instituicao "1" -- "0..*" Professor : vincula
    Professor "1" -- "0..*" CreditoSemestralProfessor : recebe

    Conta "1" -- "0..*" TransacaoGeral : registra
    TransacaoGeral --> TipoTransacao
    TransacaoGeral <|-- Envio
    TransacaoGeral <|-- TransferenciaEntreAlunos
    TransacaoGeral <|-- ResgateVantagem

    Professor "1" -- "0..*" Envio : realiza
    Aluno "1" -- "0..*" Envio : recebe

    Aluno "1" -- "0..*" SolicitacaoTransferencia : remetente
    Aluno "1" -- "0..*" SolicitacaoTransferencia : destinatario
    Professor "1" -- "0..*" SolicitacaoTransferencia : avaliador
    SolicitacaoTransferencia --> StatusSolicitacaoTransferencia
    SolicitacaoTransferencia "1" -- "0..*" TransferenciaEntreAlunos : gera

    EmpresaParceira "1" -- "0..*" Vantagem : oferece
    Aluno "1" -- "0..*" ResgateVantagem : efetua
    Vantagem "1" -- "0..*" ResgateVantagem : resgatadaEm

    %% =========================================================
    %% CAMADA MVC — CONTROLLERS, SERVICES E REPOSITORIES
    %% =========================================================
    class VantagemController {
        <<Controller>>
        +listar(empresaId) List~VantagemDTO~
        +buscar(empresaId, id) VantagemDTO
        +criar(empresaId, ..., categoria, tipoPolitica, params) VantagemDTO
        +atualizar(empresaId, id, ..., categoria, tipoPolitica, params) VantagemDTO
        +remover(empresaId, id) void
    }
    class ResgateVantagemController {
        <<Controller>>
        +catalogo(alunoId) CatalogoVantagemDTO
        +resgatar(alunoId, vantagemId) ResgateResultadoDTO
        +cancelar(alunoId, resgateId) EstadoResgateDTO
    }
    class EstadoResgateController {
        <<Controller>>
        +consultar(resgateId) EstadoResgateDTO
        +confirmar(empresaId, resgateId) EstadoResgateDTO
    }
    class ExtratoController {
        <<Controller>>
        +extrato(usuarioId, categoria) ExtratoDTO
    }

    class VantagemService {
        <<Service>>
        +listar(empresaId) List~VantagemDTO~
        +criar(..., categoria, tipoPolitica, params) VantagemDTO
        +atualizar(..., categoria, tipoPolitica, params) VantagemDTO
        +remover(empresaId, id) void
    }
    class ResgateVantagemService {
        <<Service>>
        +catalogo(alunoId) CatalogoVantagemDTO
        +resgatar(alunoId, vantagemId) ResgateResultadoDTO
        +consultar(resgateId) EstadoResgateDTO
        +confirmar(empresaId, resgateId) EstadoResgateDTO
        +cancelar(alunoId, resgateId) EstadoResgateDTO
    }
    class ExtratoService {
        <<Service>>
        +gerarExtrato(usuarioId, categoria) Optional~ExtratoDTO~
    }
    class NotificacaoService {
        <<Service>>
        +notificarRecebimento(aluno, professor, qtd, motivo) void
        +notificarResgate(aluno, vantagem, codigo, beneficio) void
    }

    class VantagemRepository {
        <<Repository>>
        +findAtivas() List~Vantagem~
        +findAtivasByEmpresaId(empresaId) List~Vantagem~
    }
    class TransacaoRepository {
        <<Repository>>
        +findByContaIdOrderByDataHoraDescIdDesc(contaId) List~TransacaoGeral~
        +findResgateById(id) Optional~ResgateVantagem~
        +findResgateByIdParaAtualizacao(id) Optional~ResgateVantagem~
        +countResgatesByAlunoId(alunoId) long
        +somarMoedasRecebidasPorAlunoId(alunoId) Long
    }
    class ContaRepository {
        <<Repository>>
        +findByUsuarioId(usuarioId) Optional~Conta~
        +findByUsuarioIdParaAtualizacao(usuarioId) Optional~Conta~
    }

    VantagemController --> VantagemService
    ResgateVantagemController --> ResgateVantagemService
    EstadoResgateController --> ResgateVantagemService
    ExtratoController --> ExtratoService

    VantagemService --> VantagemRepository
    ResgateVantagemService --> VantagemRepository
    ResgateVantagemService --> TransacaoRepository
    ResgateVantagemService --> ContaRepository
    ResgateVantagemService --> NotificacaoService
    ExtratoService --> ContaRepository
    ExtratoService --> TransacaoRepository
    NotificacaoService ..> EmailPendente : agenda outbox

    VantagemRepository ..> Vantagem
    TransacaoRepository ..> TransacaoGeral
    ContaRepository ..> Conta

    %% =========================================================
    %% GOF 1 — STRATEGY (Politicas de Beneficio)
    %% =========================================================
    class CalculadoraBeneficio {
        <<Context - Strategy>>
        -Map~TipoPoliticaBeneficio, PoliticaBeneficio~ estrategias
        +resolver(tipo) PoliticaBeneficio
        +validar(tipo, params, custoBase) void
        +calcular(tipo, contexto) ResultadoBeneficio
        +calcular(estrategia, contexto) ResultadoBeneficio
    }
    class PoliticaBeneficio {
        <<interface - Strategy>>
        +tipo() TipoPoliticaBeneficio
        +validarParametros(params, custoBase) void
        +calcular(contexto) ResultadoBeneficio
    }
    class BeneficioFixo
    class BeneficioPercentual
    class BeneficioProgressivo
    class BeneficioPorPontuacao
    class AplicacaoBeneficio {
        <<Embeddable - Snapshot>>
        -StatusAplicacaoBeneficio status
        -TipoPoliticaBeneficio tipoPolitica
        -Integer custoOriginal
        -Integer desconto
        -Integer custoFinal
        -String descricaoAplicada
        +registrarCalculo(resultado) void
        +aplicar() void
        +rejeitar(motivo) void
    }

    VantagemService --> CalculadoraBeneficio : valida parametros
    ResgateVantagemService --> CalculadoraBeneficio : calcula beneficio
    CalculadoraBeneficio o-- PoliticaBeneficio : delega
    PoliticaBeneficio <|.. BeneficioFixo
    PoliticaBeneficio <|.. BeneficioPercentual
    PoliticaBeneficio <|.. BeneficioProgressivo
    PoliticaBeneficio <|.. BeneficioPorPontuacao
    ResgateVantagem *-- AplicacaoBeneficio : snapshot imutavel

    %% =========================================================
    %% GOF 2 — STATE (Ciclo de Vida do Resgate)
    %% =========================================================
    class MaquinaEstadoResgate {
        <<Context - State>>
        -Map~StatusResgate, EstadoResgate~ estados
        +transicionar(atual, evento) StatusResgate
    }
    class EstadoResgate {
        <<interface - State>>
        +status() StatusResgate
        +transicionar(evento) StatusResgate
    }
    class EstadoSolicitado
    class EstadoAguardandoUtilizacao
    class EstadoTerminal

    ResgateVantagemService --> MaquinaEstadoResgate : controla transicoes
    MaquinaEstadoResgate o-- EstadoResgate : delega
    EstadoResgate <|.. EstadoSolicitado
    EstadoResgate <|.. EstadoAguardandoUtilizacao
    EstadoResgate <|.. EstadoTerminal

    %% =========================================================
    %% GOF 3 — FACTORY METHOD (Documentos de Resgate)
    %% =========================================================
    class SeletorEmissorDocumento {
        <<Registry>>
        -Map~CategoriaVantagem, EmissorDocumentoResgate~ emissores
        +selecionar(categoria) EmissorDocumentoResgate
    }
    class EmissorDocumentoResgate {
        <<abstract - Creator>>
        +emitir(contexto) DocumentoResgate
        +categoria() CategoriaVantagem
        #criarDocumento(contexto, codigo) DocumentoResgate
    }
    class EmissorCupomRestaurante
    class EmissorComprovanteMensalidade
    class EmissorVoucherProduto
    class DocumentoResgate {
        <<interface - Product>>
        +codigo() String
        +resgateId() Long
        +tipo() TipoDocumentoResgate
        +emissao() Date
        +validade() Date
        +titulo() String
        +conteudo() String
    }
    class CupomRestaurante
    class ComprovanteMensalidade
    class VoucherProduto

    ResgateVantagemService --> SeletorEmissorDocumento : seleciona creator
    SeletorEmissorDocumento o-- EmissorDocumentoResgate
    EmissorDocumentoResgate <|-- EmissorCupomRestaurante
    EmissorDocumentoResgate <|-- EmissorComprovanteMensalidade
    EmissorDocumentoResgate <|-- EmissorVoucherProduto
    EmissorDocumentoResgate ..> DocumentoResgate : cria
    DocumentoResgate <|.. CupomRestaurante
    DocumentoResgate <|.. ComprovanteMensalidade
    DocumentoResgate <|.. VoucherProduto
    EmissorCupomRestaurante ..> CupomRestaurante : instancia
    EmissorComprovanteMensalidade ..> ComprovanteMensalidade : instancia
    EmissorVoucherProduto ..> VoucherProduto : instancia
```

---

## 2. Detalhamento dos Value Objects, Embeddables e Enumerações dos Padrões GoF

Para complementar o diagrama consolidado sem sobrecarregar sua leitura, abaixo estão os tipos auxiliares e enumerações que sustentam cada padrão:

```mermaid
classDiagram
    direction LR

    %% Strategy Value Objects & Enums
    class TipoPoliticaBeneficio {
        <<enumeration>>
        FIXO
        PERCENTUAL
        PROGRESSIVO
        POR_PONTUACAO
    }
    class StatusAplicacaoBeneficio {
        <<enumeration>>
        PENDENTE
        CALCULADA
        APLICADA
        REJEITADA
    }
    class ParametrosPoliticaBeneficio {
        <<Embeddable>>
        -Integer valorDesconto
        -Integer percentualPorResgate
        -Integer percentualMaximo
        -Integer pontuacaoMinima
    }
    class ContextoBeneficio {
        <<record>>
        +int custoBase
        +ParametrosPoliticaBeneficio parametros
        +int saldoAluno
        +int pontuacaoAluno
        +long resgatesAnterioresAluno
    }
    class ResultadoBeneficio {
        <<record>>
        +int custoOriginal
        +int custoFinal
        +int desconto
        +TipoPoliticaBeneficio tipoPolitica
        +String descricaoAplicada
    }

    %% State Enums
    class StatusResgate {
        <<enumeration>>
        SOLICITADO
        AGUARDANDO_UTILIZACAO
        CONFIRMADO
        CANCELADO
        EXPIRADO
    }
    class EventoResgate {
        <<enumeration>>
        DOCUMENTO_EMITIDO
        CONFIRMAR
        CANCELAR
        EXPIRAR
    }

    %% Factory Method Value Objects & Enums
    class CategoriaVantagem {
        <<enumeration>>
        RESTAURANTE
        MENSALIDADE
        PRODUTO
    }
    class TipoDocumentoResgate {
        <<enumeration>>
        CUPOM_RESTAURANTE
        COMPROVANTE_MENSALIDADE
        VOUCHER_PRODUTO
    }
    class ContextoDocumentoResgate {
        <<record>>
        +Long resgateId
        +String alunoNome
        +String vantagemNome
        +String empresaNome
        +String beneficio
        +int custoFinal
        +Date emissao
        +Date validade
    }

    ContextoBeneficio --> ParametrosPoliticaBeneficio
    ResultadoBeneficio --> TipoPoliticaBeneficio
```

---

## 3. Alterações Estruturais Significativas (`diagrama-classes-v2` → `v3`)

| Área | Release anterior (`diagrama-classes-v2.pdf`) | Release atual (`lab5` — `v3`) | Motivação arquitetural |
|---|---|---|---|
| **Separação MVC** | Regras de negócio acopladas dentro das entidades de domínio (ex.: `ResgateVantagem.efetuarResgate()`, `Conta.gerarExtrato()`, `Professor.avaliarTransferencia()`). | Entidades JPA enxutas (`model.*`) e regras de caso de uso desacopladas em `controller.*` → `service.*` → `repository.*`. | Atende **RNF-001** (MVC) e **RNF-002** (ORM/Spring Data JPA), facilitando injeção de dependência, controle transacional e testes unitários. |
| **Políticas de Benefício (Strategy — 2.2)** | `Vantagem` possuía apenas `custo` fixo; toda vantagem seguia uma única regra de débito. | `Vantagem` ganha `tipoPolitica` + `@Embedded ParametrosPoliticaBeneficio`; `CalculadoraBeneficio` resolve `PoliticaBeneficio` (`BeneficioFixo`, `BeneficioPercentual`, `BeneficioProgressivo`, `BeneficioPorPontuacao`) via `Map` injetado pelo Spring; `ResgateVantagem` persiste o *snapshot* imutável `@Embedded AplicacaoBeneficio`. | Elimina `if`/`switch` crescentes no cálculo e na validação; garante que mudanças futuras na política da vantagem não alterem cupons, e-mails ou extratos antigos. |
| **Ciclo de Vida do Resgate (State — 2.3)** | `ResgateVantagem` não possuía estado nem controle de utilização/cancelamento/expiração. | `ResgateVantagem` ganha `status: StatusResgate`; `EstadoResgateController` expõe consulta e confirmação pela empresa; `ResgateVantagemController` expõe cancelamento pelo aluno; `MaquinaEstadoResgate` delega transições para `EstadoResgate` (`EstadoSolicitado`, `EstadoAguardandoUtilizacao`, `EstadoTerminal`). | Encapsula regras por estado e rejeita transições inválidas com HTTP `409 Conflict` (incluindo expiração automática na consulta). |
| **Documentos de Resgate (Factory Method — 2.4)** | `ResgateVantagem` gerava apenas uma string `codigoCupom` igual para qualquer tipo de vantagem. | `Vantagem` ganha `categoria: CategoriaVantagem`; `SeletorEmissorDocumento` seleciona a subclasse de `EmissorDocumentoResgate` (`EmissorCupomRestaurante`, `EmissorComprovanteMensalidade`, `EmissorVoucherProduto`), que implementa o Factory Method `criarDocumento()` produzindo `DocumentoResgate` (`CupomRestaurante`, `ComprovanteMensalidade`, `VoucherProduto`). `ResgateVantagem` persiste o *snapshot* (`tipoDocumento`, `dataValidadeDocumento`, `tituloDocumento`, `conteudoDocumento`). | Permite adicionar novos formatos/categorias de documento sem alterar o fluxo principal de `ResgateVantagemService` (Princípio Aberto/Fechado). |
| **Transferências, Crédito Semestral e Outbox** | `StatusSolicitacaoTransferencia` possuía apenas 3 valores; notificações síncronas acopladas às entidades. | `StatusSolicitacaoTransferencia` adiciona `CANCELADA`; `SolicitacaoTransferencia` ganha `justificativa`, `observacaoAvaliador` e `dataAvaliacao`; entram `CreditoSemestralProfessor` (idempotência do RF-003) e `EmailPendente` (padrão Transactional Outbox). | Garante integridade transacional, rastreabilidade de avaliações e entrega confiável de e-mails. |
