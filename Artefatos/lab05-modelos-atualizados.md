# Modelos atualizados — Lab 05

Este documento representa o código da branch `lab5` após a implementação das três funcionalidades escolhidas. Nomes de classes, estados, endpoints, persistência e integrações correspondem à implementação.

## 1. Rastreabilidade

| Item | Problema | GoF | Evidência principal |
|---|---|---|---|
| 2.2 | Políticas de desconto variáveis sem condicionais crescentes | Strategy | `PoliticaBeneficio`, quatro estratégias e `CalculadoraBeneficio` |
| 2.3 | Regras diferentes conforme o estado do resgate | State | `EstadoResgate` e `MaquinaEstadoResgate` |
| 2.4 | Documentos diferentes conforme a categoria da vantagem | Factory Method | `EmissorDocumentoResgate` e três emissores concretos |

## 2. Diagrama de classes integrado ao MVC

```mermaid
classDiagram
    class ResgateVantagemController {
        +catalogo(alunoId)
        +resgatar(alunoId, vantagemId)
        +cancelar(alunoId, resgateId)
    }
    class EstadoResgateController {
        +consultar(resgateId)
        +confirmar(empresaId, resgateId)
    }
    class ResgateVantagemService {
        +catalogo(alunoId)
        +resgatar(alunoId, vantagemId)
        +consultar(resgateId)
        +cancelar(alunoId, resgateId)
        +confirmar(empresaId, resgateId)
    }
    class TransacaoRepository {
        <<repository>>
        +findResgateById(id)
        +countResgatesByAlunoId(alunoId)
    }
    class ResgateVantagem {
        +status StatusResgate
        +codigoCupom String
        +tipoDocumento TipoDocumentoResgate
        +dataValidadeDocumento Date
        +aplicacaoBeneficio AplicacaoBeneficio
    }
    class Vantagem {
        +categoria CategoriaVantagem
        +tipoPolitica TipoPoliticaBeneficio
        +parametrosPolitica ParametrosPoliticaBeneficio
    }

    ResgateVantagemController --> ResgateVantagemService
    EstadoResgateController --> ResgateVantagemService
    ResgateVantagemService --> TransacaoRepository
    TransacaoRepository --> ResgateVantagem
    ResgateVantagem --> Vantagem

    class PoliticaBeneficio {
        <<interface Strategy>>
        +tipo()
        +validarParametros()
        +calcular()
    }
    class BeneficioFixo
    class BeneficioPercentual
    class BeneficioProgressivo
    class BeneficioPorPontuacao
    class CalculadoraBeneficio {
        -estrategias Map
        +calcular()
    }
    PoliticaBeneficio <|.. BeneficioFixo
    PoliticaBeneficio <|.. BeneficioPercentual
    PoliticaBeneficio <|.. BeneficioProgressivo
    PoliticaBeneficio <|.. BeneficioPorPontuacao
    CalculadoraBeneficio o-- PoliticaBeneficio
    ResgateVantagemService --> CalculadoraBeneficio
    ResgateVantagem *-- AplicacaoBeneficio

    class EstadoResgate {
        <<interface State>>
        +status()
        +transicionar(evento)
    }
    class EstadoSolicitado
    class EstadoAguardandoUtilizacao
    class EstadoTerminal
    class MaquinaEstadoResgate {
        -estados Map
        +transicionar(atual, evento)
    }
    EstadoResgate <|.. EstadoSolicitado
    EstadoResgate <|.. EstadoAguardandoUtilizacao
    EstadoResgate <|.. EstadoTerminal
    MaquinaEstadoResgate o-- EstadoResgate
    ResgateVantagemService --> MaquinaEstadoResgate

    class EmissorDocumentoResgate {
        <<abstract Creator>>
        +categoria()
        +emitir(contexto)
        #criarDocumento(contexto)
    }
    class EmissorCupomRestaurante
    class EmissorComprovanteMensalidade
    class EmissorVoucherProduto
    class DocumentoResgate {
        <<Product>>
    }
    class SeletorEmissorDocumento {
        -emissores Map
        +selecionar(categoria)
    }
    EmissorDocumentoResgate <|-- EmissorCupomRestaurante
    EmissorDocumentoResgate <|-- EmissorComprovanteMensalidade
    EmissorDocumentoResgate <|-- EmissorVoucherProduto
    EmissorDocumentoResgate ..> DocumentoResgate
    SeletorEmissorDocumento o-- EmissorDocumentoResgate
    ResgateVantagemService --> SeletorEmissorDocumento
```

## 3. Diagramas de estado

### 3.1 Funcionalidade 2.2 — `AplicacaoBeneficio`

```mermaid
stateDiagram-v2
    [*] --> PENDENTE: pendente()
    PENDENTE --> CALCULADA: registrarCalculo(resultado)
    PENDENTE --> REJEITADA: rejeitar(motivo)
    CALCULADA --> APLICADA: debito aceito / aplicar()
    CALCULADA --> REJEITADA: saldo insuficiente / rejeitar(motivo)
    APLICADA --> [*]: snapshot persistido
    REJEITADA --> [*]: rollback do resgate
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
    end
    subgraph Sistema
        B{Estratégia valida?}
        C[Persiste vantagem]
        D[Monta ContextoBeneficio]
        E[Calculadora delega à Strategy]
        F{Saldo cobre custo final?}
        G[Persiste snapshot APLICADA]
        H[Rejeita e executa rollback]
    end
    subgraph Aluno
        I[Consulta catálogo e resgata]
    end
    A --> B
    B -- não --> A
    B -- sim --> C --> I --> D --> E --> F
    F -- sim --> G
    F -- não --> H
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
    C -- ALIMENTACAO --> D[EmissorCupomRestaurante]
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

```mermaid
flowchart LR
    subgraph Cliente
        B[Browser: HTML, CSS e JavaScript]
    end
    subgraph ServidorAplicacao
        APP[Spring Boot / JVM 21]
        MVC[Controllers, Services e Repositories]
        OUTBOX[EmailOutboxProcessor]
        UPLOAD[Diretório de uploads]
        APP --- MVC
        APP --- OUTBOX
        APP --- UPLOAD
    end
    subgraph Dados
        DB[(MySQL)]
    end
    subgraph ServicosExternos
        RESEND[Resend API]
        SMTP[Servidor SMTP alternativo]
        OLLAMA[Ollama opcional]
    end

    B -->|HTTP ou HTTPS| APP
    MVC -->|JDBC| DB
    OUTBOX -->|consulta e atualização JDBC| DB
    OUTBOX -->|HTTPS quando provider=resend| RESEND
    OUTBOX -->|SMTP quando provider=smtp| SMTP
    APP -->|HTTP local para recursos de IA| OLLAMA
```

## 8. Resultado da auditoria

- Os diagramas antigos de classes e componentes não continham Strategy, State, Factory Method nem o outbox; permanecem apenas como histórico.
- O planejamento anterior chamado “funcionalidade 2.3” modelava estados inexistentes de `Vantagem`. Ele foi substituído pela especificação do ciclo real de `ResgateVantagem`.
- Os diagramas atuais usam exclusivamente classes, campos, estados e integrações presentes no código.
