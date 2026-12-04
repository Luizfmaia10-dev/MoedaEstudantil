# Modelos atualizados — Lab 05

Este documento representa o código da branch `lab5` após a implementação das três funcionalidades escolhidas. Nomes de classes, estados, endpoints, persistência e integrações correspondem à implementação.

## 1. Rastreabilidade

| Item | Problema | GoF | Evidência principal |
|---|---|---|---|
| 2.2 | Políticas de desconto variáveis sem condicionais crescentes | Strategy | `PoliticaBeneficio`, quatro estratégias e `CalculadoraBeneficio` |
| 2.3 | Regras diferentes conforme o estado do resgate | State | `EstadoResgate` e `MaquinaEstadoResgate` |
| 2.4 | Documentos diferentes conforme a categoria da vantagem | Factory Method | `EmissorDocumentoResgate` e três emissores concretos |

## 2. Diagrama de classes integrado ao MVC

> Para a atualização completa do diagrama de classes das releases anteriores (`diagrama-classes-v2.pdf`) incluindo todo o modelo de domínio (`Usuario`, `Aluno`, `Professor`, `EmpresaParceira`, `Instituicao`, `Conta`, `TransacaoGeral`, `Envio`, `SolicitacaoTransferencia`), enums, value objects e tabela de alterações estruturais, consulte [diagrama-classes-v3.md](diagrama-classes-v3.md).

```mermaid
classDiagram
    class VantagemController {
        <<Controller>>
        +criar(..., categoria, tipoPolitica, params)
        +atualizar(..., categoria, tipoPolitica, params)
    }
    class ResgateVantagemController {
        <<Controller>>
        +catalogo(alunoId)
        +resgatar(alunoId, vantagemId)
        +cancelar(alunoId, resgateId)
    }
    class EstadoResgateController {
        <<Controller>>
        +consultar(resgateId)
        +confirmar(empresaId, resgateId)
    }
    class VantagemService {
        <<Service>>
        +criar(..., categoria, tipoPolitica, params)
        +atualizar(..., categoria, tipoPolitica, params)
    }
    class ResgateVantagemService {
        <<Service>>
        +catalogo(alunoId)
        +resgatar(alunoId, vantagemId)
        +consultar(resgateId)
        +cancelar(alunoId, resgateId)
        +confirmar(empresaId, resgateId)
    }
    class ExtratoService {
        <<Service>>
        +gerarExtrato(usuarioId, categoria)
    }
    class NotificacaoService {
        <<Service>>
        +notificarResgate(aluno, vantagem, codigo, beneficio)
    }
    class VantagemRepository {
        <<Repository>>
        +findAtivas()
        +findAtivasByEmpresaId(empresaId)
    }
    class TransacaoRepository {
        <<Repository>>
        +findResgateById(id)
        +findResgateByIdParaAtualizacao(id)
        +countResgatesByAlunoId(alunoId)
        +somarMoedasRecebidasPorAlunoId(alunoId)
    }
    class ContaRepository {
        <<Repository>>
        +findByUsuarioId(usuarioId)
        +findByUsuarioIdParaAtualizacao(usuarioId)
    }
    class Usuario {
        <<abstract>>
    }
    class Aluno
    class EmpresaParceira
    class Conta
    class TransacaoGeral {
        <<abstract>>
    }
    class ResgateVantagem {
        +status StatusResgate
        +codigoCupom String
        +tipoDocumento TipoDocumentoResgate
        +dataValidadeDocumento Date
        +tituloDocumento String
        +conteudoDocumento String
        +aplicacaoBeneficio AplicacaoBeneficio
    }
    class Vantagem {
        +categoria CategoriaVantagem
        +tipoPolitica TipoPoliticaBeneficio
        +parametrosPolitica ParametrosPoliticaBeneficio
    }

    Usuario <|-- Aluno
    Usuario <|-- EmpresaParceira
    Usuario "1" -- "1" Conta
    Conta "1" -- "0..*" TransacaoGeral
    TransacaoGeral <|-- ResgateVantagem
    EmpresaParceira "1" -- "0..*" Vantagem
    Aluno "1" -- "0..*" ResgateVantagem
    Vantagem "1" -- "0..*" ResgateVantagem

    VantagemController --> VantagemService
    ResgateVantagemController --> ResgateVantagemService
    EstadoResgateController --> ResgateVantagemService
    VantagemService --> VantagemRepository
    ResgateVantagemService --> VantagemRepository
    ResgateVantagemService --> TransacaoRepository
    ResgateVantagemService --> ContaRepository
    ResgateVantagemService --> NotificacaoService
    ExtratoService --> ContaRepository
    ExtratoService --> TransacaoRepository
    VantagemRepository ..> Vantagem
    TransacaoRepository ..> ResgateVantagem
    ContaRepository ..> Conta

    class PoliticaBeneficio {
        <<interface - Strategy>>
        +tipo() TipoPoliticaBeneficio
        +validarParametros(params, custoBase)
        +calcular(contexto) ResultadoBeneficio
    }
    class BeneficioFixo
    class BeneficioPercentual
    class BeneficioProgressivo
    class BeneficioPorPontuacao
    class CalculadoraBeneficio {
        <<Context - Strategy>>
        -estrategias Map~TipoPoliticaBeneficio, PoliticaBeneficio~
        +validar(tipo, params, custoBase)
        +calcular(tipo, contexto)
    }
    class AplicacaoBeneficio {
        <<Embeddable - Snapshot>>
        +status StatusAplicacaoBeneficio
        +custoOriginal Integer
        +desconto Integer
        +custoFinal Integer
        +descricaoAplicada String
    }
    PoliticaBeneficio <|.. BeneficioFixo
    PoliticaBeneficio <|.. BeneficioPercentual
    PoliticaBeneficio <|.. BeneficioProgressivo
    PoliticaBeneficio <|.. BeneficioPorPontuacao
    CalculadoraBeneficio o-- PoliticaBeneficio
    VantagemService --> CalculadoraBeneficio
    ResgateVantagemService --> CalculadoraBeneficio
    ResgateVantagem *-- AplicacaoBeneficio

    class EstadoResgate {
        <<interface - State>>
        +status() StatusResgate
        +transicionar(evento) StatusResgate
    }
    class EstadoSolicitado
    class EstadoAguardandoUtilizacao
    class EstadoTerminal
    class MaquinaEstadoResgate {
        <<Context - State>>
        -estados Map~StatusResgate, EstadoResgate~
        +transicionar(atual, evento) StatusResgate
    }
    EstadoResgate <|.. EstadoSolicitado
    EstadoResgate <|.. EstadoAguardandoUtilizacao
    EstadoResgate <|.. EstadoTerminal
    MaquinaEstadoResgate o-- EstadoResgate
    ResgateVantagemService --> MaquinaEstadoResgate

    class EmissorDocumentoResgate {
        <<abstract - Creator>>
        +categoria() CategoriaVantagem
        +emitir(contexto) DocumentoResgate
        #criarDocumento(contexto, codigo) DocumentoResgate
    }
    class EmissorCupomRestaurante
    class EmissorComprovanteMensalidade
    class EmissorVoucherProduto
    class DocumentoResgate {
        <<interface - Product>>
        +codigo() String
        +tipo() TipoDocumentoResgate
        +validade() Date
        +titulo() String
        +conteudo() String
    }
    class CupomRestaurante
    class ComprovanteMensalidade
    class VoucherProduto
    class SeletorEmissorDocumento {
        -emissores Map~CategoriaVantagem, EmissorDocumentoResgate~
        +selecionar(categoria) EmissorDocumentoResgate
    }
    EmissorDocumentoResgate <|-- EmissorCupomRestaurante
    EmissorDocumentoResgate <|-- EmissorComprovanteMensalidade
    EmissorDocumentoResgate <|-- EmissorVoucherProduto
    EmissorDocumentoResgate ..> DocumentoResgate
    DocumentoResgate <|.. CupomRestaurante
    DocumentoResgate <|.. ComprovanteMensalidade
    DocumentoResgate <|.. VoucherProduto
    EmissorCupomRestaurante ..> CupomRestaurante
    EmissorComprovanteMensalidade ..> ComprovanteMensalidade
    EmissorVoucherProduto ..> VoucherProduto
    SeletorEmissorDocumento o-- EmissorDocumentoResgate
    ResgateVantagemService --> SeletorEmissorDocumento
```

## 3. Diagramas de estado

### 3.1 Funcionalidade 2.2 — `AplicacaoBeneficio`

```mermaid
stateDiagram-v2
    [*] --> PENDENTE: resgateSolicitado [vantagem ativa e custoBase > 0] / pendente()
    PENDENTE --> CALCULADA: estrategiaExecutada [politica valida] / registrarCalculo(resultado)
    PENDENTE --> REJEITADA: erroPreCalculo [politica ou contexto invalido] / rejeitar(motivo)
    CALCULADA --> APLICADA: debitoConfirmado [saldoAluno >= custoFinal] / aplicar()
    CALCULADA --> REJEITADA: debitoRecusado [saldoAluno < custoFinal] / rejeitar(motivo)
    APLICADA --> [*]: snapshot persistido
    REJEITADA --> [*]: rollback do resgate (HTTP 400)
```

### 3.2 Funcionalidade 2.3 — `ResgateVantagem`

```mermaid
stateDiagram-v2
    [*] --> SOLICITADO: aluno solicita resgate
    SOLICITADO --> AGUARDANDO_UTILIZACAO: DOCUMENTO_EMITIDO
    AGUARDANDO_UTILIZACAO --> CONFIRMADO: empresa responsável confirma
    AGUARDANDO_UTILIZACAO --> CANCELADO: aluno proprietário cancela
    AGUARDANDO_UTILIZACAO --> EXPIRADO: validade terminou e resgate é consultado
    CONFIRMADO --> [*]
    CANCELADO --> [*]
    EXPIRADO --> [*]
```

Estados terminais rejeitam novos eventos com HTTP `409 Conflict`. A consulta e as transições bloqueiam a linha do resgate para evitar confirmações concorrentes.

### 3.3 Funcionalidade 2.4 — emissão de `DocumentoResgate`

Este é o ciclo transitório de emissão; apenas o snapshot final é persistido em `ResgateVantagem`.

```mermaid
stateDiagram-v2
    [*] --> CONTEXTO_MONTADO: resgate e benefício calculados
    CONTEXTO_MONTADO --> CRIADOR_SELECIONADO: categoria resolve emissor
    CRIADOR_SELECIONADO --> DOCUMENTO_EMITIDO: Factory Method criarDocumento()
    DOCUMENTO_EMITIDO --> SNAPSHOT_PERSISTIDO: código, tipo, validade, título e conteúdo
    SNAPSHOT_PERSISTIDO --> NOTIFICACAO_AGENDADA: outbox de e-mail
    NOTIFICACAO_AGENDADA --> [*]
```

## 4. Diagramas de atividade

### 4.1 Strategy

```mermaid
flowchart TB
    subgraph Empresa
        A[Seleciona política e parâmetros]
        A2[Corrige parâmetros] --> A
    end
    subgraph Sistema
        B{Estratégia valida parâmetros?}
        B2[Retorna HTTP 400]
        C[Persiste vantagem]
        V{Vantagem ativa?}
        V2[Retorna HTTP 404]
        D[Monta ContextoBeneficio e inicia PENDENTE]
        E[Calculadora delega à Strategy -> CALCULADA]
        F{Saldo cobre custo final?}
        G[Debita e persiste snapshot APLICADA]
        H[Marca REJEITADA, rollback e HTTP 400]
    end
    subgraph Aluno
        I[Consulta catálogo e solicita resgate]
        J[Recebe cupom com benefício aplicado]
        K[Visualiza erro de validação/saldo]
    end
    A --> B
    B -- não --> B2 --> A2
    B -- sim --> C --> I --> V
    V -- não --> V2 --> K
    V -- sim --> D --> E --> F
    F -- sim --> G --> J
    F -- não --> H --> K
```

### 4.2 State

```mermaid
flowchart TB
    subgraph Aluno
        A[Solicita resgate]
        K[Solicita cancelamento]
    end
    subgraph Sistema
        B[Cria resgate SOLICITADO]
        C[Emite documento]
        D[Transita para AGUARDANDO_UTILIZACAO]
        E{Validade terminou?}
        F[Transita para EXPIRADO]
        G{Evento recebido}
    end
    subgraph Empresa
        H[Confirma utilização]
    end
    A --> B --> C --> D --> E
    E -- sim --> F
    E -- não --> G
    K --> G
    H --> G
    G -- confirmar pela empresa responsável --> I[CONFIRMADO]
    G -- cancelar pelo aluno proprietário --> J[CANCELADO]
```

### 4.3 Factory Method

```mermaid
flowchart TB
    A[Resgate com categoria] --> B[SeletorEmissorDocumento]
    B --> C{Categoria}
    C -- RESTAURANTE --> D[EmissorCupomRestaurante]
    C -- MENSALIDADE --> E[EmissorComprovanteMensalidade]
    C -- PRODUTO --> F[EmissorVoucherProduto]
    D --> G[emitir: valida contexto e chama criarDocumento]
    E --> G
    F --> G
    G --> H[Persiste snapshot do documento]
    H --> I[Agenda e-mail]
```

## 5. Sequência integrada do resgate

```mermaid
sequenceDiagram
    autonumber
    actor A as Aluno
    participant C as ResgateVantagemController
    participant S as ResgateVantagemService
    participant R as Repositories
    participant B as CalculadoraBeneficio
    participant F as SeletorEmissorDocumento
    participant M as MaquinaEstadoResgate
    participant N as NotificacaoService

    A->>C: POST /api/alunos/{alunoId}/resgates/{vantagemId}
    C->>S: resgatar(alunoId, vantagemId)
    S->>R: busca aluno, vantagem e bloqueia conta
    S->>B: calcular(tipoPolitica, contexto)
    B-->>S: ResultadoBeneficio
    alt saldo insuficiente
        S-->>A: 400 e rollback
    else saldo suficiente
        S->>R: salva resgate SOLICITADO
        S->>F: selecionar(categoria).emitir(contexto)
        F-->>S: DocumentoResgate
        S->>M: transicionar(SOLICITADO, DOCUMENTO_EMITIDO)
        M-->>S: AGUARDANDO_UTILIZACAO
        S->>R: salva snapshots e estado
        S->>N: notificarResgate(...)
        N-->>S: e-mails adicionados ao outbox
        S-->>A: 201 com cupom, benefício e estado
    end
```

## 6. Modelo entidade-relacionamento relevante

```mermaid
erDiagram
    USUARIO ||--o| ALUNO : especializa
    USUARIO ||--o| EMPRESA_PARCEIRA : especializa
    USUARIO ||--|| CONTA : possui
    EMPRESA_PARCEIRA ||--o{ VANTAGEM : cadastra
    CONTA ||--o{ TRANSACAO : registra
    ALUNO ||--o{ TRANSACAO : realiza_resgate
    VANTAGEM ||--o{ TRANSACAO : aparece_no_resgate

    VANTAGEM {
        bigint id PK
        bigint empresa_id FK
        string categoria
        string tipo_politica
        int custo_moedas
        boolean ativa
        int politica_valor_desconto
        int politica_percentual_por_resgate
        int politica_percentual_maximo
        int politica_pontuacao_minima
    }
    TRANSACAO {
        bigint id PK
        string tipo_transacao
        bigint conta_id FK
        bigint aluno_id FK
        bigint vantagem_id FK
        string status_resgate
        string codigo_cupom
        string tipo_documento
        datetime data_validade_documento
        string beneficio_status
        string beneficio_tipo_politica
        int beneficio_custo_original
        int beneficio_desconto
        int beneficio_custo_final
    }
```

`ResgateVantagem` usa herança `SINGLE_TABLE`; por isso os campos específicos ficam na tabela `transacao` e são nulos para outros tipos de transação.

## 7. Diagrama de implantação

Representação da infraestrutura necessária para execução do sistema, detalhando dispositivos (`«device»`), ambientes de execução (`«execution environment»`), artefatos implantados (`«artifact»`), armazenamento, serviços externos e protocolos/portas de comunicação configurados em `application.properties` e `pom.xml`.

```mermaid
flowchart TB
    subgraph DevCliente["«device» Estação do Usuário (Aluno, Professor ou Empresa)"]
        subgraph Browser["«execution environment» Navegador Web"]
            UI["«artifact» Frontend SPA/MPA (HTML5, CSS3, JS ES6+)"]
            Sessao["sessionStorage (Sessão autenticada) + Web Speech API"]
            UI --- Sessao
        end
    end

    subgraph DevApp["«device» Servidor de Aplicação (Host Local ou Cloud)"]
        subgraph JVM["«execution environment» JVM (Java 21) — Spring Boot 4.1.1"]
            Tomcat["«execution environment» Apache Tomcat 11 Embutido (:8080)"]
            subgraph AppJar["«artifact» demo-0.0.1-SNAPSHOT.jar"]
                Static["Recursos Estáticos (/static e /uploads/**)"]
                MVC["Camada MVC: Controllers REST, Services (Strategy, State, Factory) e Repositories JPA"]
                Sched["Agendadores: EmailOutboxScheduler (1s) e CreditoSemestralScheduler (cron diário)"]
                Events["AutomacaoTransferenciaEventListener (Eventos de domínio + IA)"]
            end
            Tomcat --- Static
            Tomcat --- MVC
            MVC --- Sched
            MVC --- Events
        end

        subgraph FS["«storage» Sistema de Arquivos do Host"]
            Uploads["«artifact» Diretório uploads/ (Imagens JPG, PNG, WEBP, GIF — máx. 5 MB)"]
            EnvFile["«artifact» Arquivo .env (DB_*, MAIL_*, RESEND_API_KEY, OLLAMA_*)"]
        end

        Static -->|"Leitura/Escrita I/O local"| Uploads
        AppJar -.->|"spring.config.import"| EnvFile
    end

    subgraph DevDB["«device» Servidor de Banco de Dados"]
        subgraph MySQL["«execution environment» MySQL 8+ (:3306)"]
            Schema[("«database» Schema moeda_estudantil_db (Tabelas JPA + email_pendente outbox)")]
        end
    end

    subgraph DevIA["«device» Host de Inferência IA (Opcional — Local)"]
        subgraph OllamaEnv["«execution environment» Ollama Runtime (:11434)"]
            Modelo["«artifact» Modelo qwen2.5:0.5b-instruct (Fallback local se offline)"]
        end
    end

    subgraph ExtCloud["«external» Serviços Externos"]
        CDN["«service» jsDelivr CDN (GSAP 3.12.5 e ScrollTrigger)"]
        SMTP["«service» Servidor SMTP — Provider padrão (Mailpit/MailHog :1025 ou SMTP autenticado)"]
        Resend["«service» Resend API (https://api.resend.com/emails — Provider alternativo)"]
    end

    UI -->|"HTTP/HTTPS :8080 (REST/JSON, multipart/form-data, HTML/CSS/JS)"| Tomcat
    UI -->|"HTTPS :443 (Scripts JS)"| CDN

    MVC -->|"JDBC / TCP :3306 (HikariCP + Hibernate/JPA)"| Schema
    Sched -->|"JDBC / TCP :3306 (Polling outbox e crédito semestral)"| Schema

    Sched -->|"SMTP / STARTTLS (app.mail.provider=smtp — padrão)"| SMTP
    Sched -->|"HTTPS / REST JSON + Bearer + Idempotency-Key (app.mail.provider=resend)"| Resend

    MVC -->|"HTTP / JSON :11434 (POST /api/chat — Assistente IA)"| OllamaEnv
    Events -->|"HTTP / JSON :11434 (POST /api/chat — Avaliação automática IA)"| OllamaEnv
```

### Especificação dos Nós e Mecanismos de Comunicação

| Origem | Destino | Protocolo / Porta | Finalidade e Configuração |
|---|---|---|---|
| Navegador Web | Apache Tomcat 11 Embutido | `HTTP/HTTPS :8080` | Consumo da API REST (`/api/**`), upload de fotos (`multipart/form-data`), download das páginas estáticas e imagens (`/uploads/**`). |
| Navegador Web | jsDelivr CDN | `HTTPS :443` | Carregamento opcional de `gsap.min.js` e `ScrollTrigger.min.js` para animações e modais. |
| Spring Boot (MVC / Schedulers) | MySQL 8+ | `JDBC / TCP :3306` | Persistência relacional via HikariCP + Hibernate/Spring Data JPA (`DB_URL`, `DB_USER`, `DB_PASSWORD`). No perfil de testes automatizados é substituído por **H2 em memória**. |
| Spring Boot (`ArquivoStorageService` / `UploadWebConfig`) | Sistema de Arquivos Local | I/O de disco | Gravação e leitura das fotos das vantagens em `app.upload-dir=uploads` (limite `5MB` por arquivo). |
| `EmailOutboxProcessor` (`SmtpEmailSender`) | Servidor SMTP | `SMTP :1025` (ou `587` STARTTLS) | **Provedor padrão** (`app.mail.provider=smtp`, configurável via `MAIL_HOST`, `MAIL_PORT`, `MAIL_AUTH`, `MAIL_STARTTLS`). |
| `EmailOutboxProcessor` (`ResendEmailSender`) | Resend API | `HTTPS :443` (REST/JSON) | Provedor alternativo em nuvem (`app.mail.provider=resend`, `RESEND_API_KEY`, envio idempotente para `https://api.resend.com/emails`). |
| `OllamaInterpretador` / `OllamaAvaliador` | Ollama Runtime | `HTTP :11434` (`POST /api/chat`) | Recursos opcionais de IA local (`OLLAMA_URL`, `OLLAMA_MODEL=qwen2.5:0.5b-instruct`, timeout `8s`). Em caso de indisponibilidade, o assistente aplica fallback local (`InterpretadorTransferenciaLocal`). |

## 8. Resultado da auditoria

- Os diagramas antigos de classes e componentes não continham Strategy, State, Factory Method nem o outbox; permanecem apenas como histórico.
- O planejamento anterior chamado “funcionalidade 2.3” modelava estados inexistentes de `Vantagem`. Ele foi substituído pela especificação do ciclo real de `ResgateVantagem`.
- Os diagramas atuais usam exclusivamente classes, campos, estados e integrações presentes no código.
