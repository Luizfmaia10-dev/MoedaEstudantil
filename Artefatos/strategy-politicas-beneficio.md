# Padrão GoF Strategy — Políticas de Benefício

> Diagrama específico da funcionalidade 2.2 (Lab05S01). Para a visão integrada dos três padrões do Lab 05, consulte `lab05-modelos-atualizados.md` e `diagrama-classes-v3.md`.

Documentação visual da aplicação do padrão **Strategy** ao cálculo de benefícios em vantagens do Sistema de Moeda Estudantil, contendo os diagramas de **Classes**, **Estados** (`AplicacaoBeneficio`) e **Atividades** com raias de responsabilidade e fluxos alternativos.

---

## 1. Diagrama de Classes (Strategy + Snapshot)

```mermaid
classDiagram
    class PoliticaBeneficio {
        <<interface>>
        +tipo() TipoPoliticaBeneficio
        +validarParametros(ParametrosPoliticaBeneficio, int) void
        +calcular(ContextoBeneficio) ResultadoBeneficio
    }

    class BeneficioFixo {
        +tipo() TipoPoliticaBeneficio
        +validarParametros(ParametrosPoliticaBeneficio, int) void
        +calcular(ContextoBeneficio) ResultadoBeneficio
    }

    class BeneficioPercentual {
        +tipo() TipoPoliticaBeneficio
        +validarParametros(ParametrosPoliticaBeneficio, int) void
        +calcular(ContextoBeneficio) ResultadoBeneficio
    }

    class BeneficioProgressivo {
        +tipo() TipoPoliticaBeneficio
        +validarParametros(ParametrosPoliticaBeneficio, int) void
        +calcular(ContextoBeneficio) ResultadoBeneficio
    }

    class BeneficioPorPontuacao {
        +tipo() TipoPoliticaBeneficio
        +validarParametros(ParametrosPoliticaBeneficio, int) void
        +calcular(ContextoBeneficio) ResultadoBeneficio
    }

    class CalculadoraBeneficio {
        -estrategias Map~TipoPoliticaBeneficio, PoliticaBeneficio~
        +resolver(TipoPoliticaBeneficio) PoliticaBeneficio
        +validar(TipoPoliticaBeneficio, ParametrosPoliticaBeneficio, int) void
        +calcular(TipoPoliticaBeneficio, ContextoBeneficio) ResultadoBeneficio
        +calcular(PoliticaBeneficio, ContextoBeneficio) ResultadoBeneficio
    }

    class ContextoBeneficio {
        +int custoBase
        +ParametrosPoliticaBeneficio parametros
        +int saldoAluno
        +int pontuacaoAluno
        +long resgatesAnterioresAluno
    }

    class ResultadoBeneficio {
        +int custoOriginal
        +int custoFinal
        +int desconto
        +TipoPoliticaBeneficio tipoPolitica
        +String descricaoAplicada
    }

    class Vantagem {
        -Long id
        -String nome
        -Integer custoMoedas
        -Boolean ativa
        -TipoPoliticaBeneficio tipoPolitica
        -ParametrosPoliticaBeneficio parametrosPolitica
    }

    class ResgateVantagem {
        -String codigoCupom
        -AplicacaoBeneficio aplicacaoBeneficio
    }

    class AplicacaoBeneficio {
        -StatusAplicacaoBeneficio status
        -TipoPoliticaBeneficio tipoPolitica
        -Integer custoOriginal
        -Integer desconto
        -Integer custoFinal
        -String descricaoAplicada
        -String motivoRejeicao
        +registrarCalculo(ResultadoBeneficio) void
        +aplicar() void
        +rejeitar(String) void
    }

    class ResgateVantagemService {
        +catalogo(Long) CatalogoVantagemDTO
        +resgatar(Long, Long) ResgateResultadoDTO
    }

    PoliticaBeneficio <|.. BeneficioFixo
    PoliticaBeneficio <|.. BeneficioPercentual
    PoliticaBeneficio <|.. BeneficioProgressivo
    PoliticaBeneficio <|.. BeneficioPorPontuacao

    CalculadoraBeneficio o-- PoliticaBeneficio : delega para
    CalculadoraBeneficio ..> ContextoBeneficio : recebe
    CalculadoraBeneficio ..> ResultadoBeneficio : retorna

    ResgateVantagemService --> CalculadoraBeneficio : usa
    ResgateVantagemService --> Vantagem : consulta
    ResgateVantagemService --> ResgateVantagem : persiste snapshot
    ResgateVantagem *-- AplicacaoBeneficio : snapshot imutavel
    AplicacaoBeneficio ..> ResultadoBeneficio : grava dados de
```

---

## 2. Diagrama de Estados — `AplicacaoBeneficio`

Representa o ciclo de vida do objeto `AplicacaoBeneficio`, explicitando **estados**, **eventos**, **condições de guarda** (`[...]`) e **ações** (`/ ...`) que provocam as transições:

```mermaid
stateDiagram-v2
    [*] --> PENDENTE : resgateSolicitado [vantagem ativa e custoBase > 0] / AplicacaoBeneficio.pendente()

    PENDENTE --> CALCULADA : estrategiaExecutada [politica valida e contexto montado] / registrarCalculo(resultado)
    PENDENTE --> REJEITADA : erroPreCalculo [politica ou contexto invalido] / rejeitar(motivo)

    CALCULADA --> APLICADA : debitoConfirmado [saldoAluno >= custoFinal] / aplicar() e persistir snapshot
    CALCULADA --> REJEITADA : debitoRecusado [saldoAluno < custoFinal] / rejeitar(motivo) e rollback

    APLICADA --> [*] : cupom emitido e snapshot imutavel preservado
    REJEITADA --> [*] : transacao desfeita e HTTP 400 retornado
```

### Tabela de Transições (`AplicacaoBeneficio`)

| Estado Origem | Evento | Condição de Guarda | Ação | Estado Destino |
|---|---|---|---|---|
| Inicial (`[*]`) | `resgateSolicitado` | Vantagem ativa, possui empresa e `custoBase > 0` | `AplicacaoBeneficio.pendente()` | `PENDENTE` |
| `PENDENTE` | `estrategiaExecutada` | Estratégia resolvida e `ContextoBeneficio` válido | `registrarCalculo(resultado)` grava `custoOriginal`, `desconto`, `custoFinal` e `descricaoAplicada` | `CALCULADA` |
| `PENDENTE` | `erroPreCalculo` | Política não suportada ou falha antes do cálculo | `rejeitar(motivo)` | `REJEITADA` |
| `CALCULADA` | `debitoConfirmado` | `saldoAluno >= resultado.custoFinal()` | Debita conta, chama `aplicar()` e salva snapshot em `ResgateVantagem` | `APLICADA` |
| `CALCULADA` | `debitoRecusado` | `saldoAluno < resultado.custoFinal()` | `rejeitar("Saldo insuficiente...")` e rollback (`400 Bad Request`) | `REJEITADA` |

> Tentativas de transições fora da tabela (ex.: `aplicar()` a partir de `PENDENTE`, `registrarCalculo()` após `CALCULADA`, ou `rejeitar()` após `APLICADA`) lançam `IllegalStateException`.

---

## 3. Diagrama de Atividades — Configuração e Resgate com Política de Benefício

Apresenta o fluxo completo separado por **raias de responsabilidade dos participantes** (`Empresa Parceira`, `Sistema` e `Aluno`), destacando decisões e **fluxos alternativos** (parâmetros inválidos, vantagem indisponível e saldo insuficiente):

```mermaid
flowchart TB
    subgraph Empresa["Empresa Parceira"]
        E1(["Inicio"]) --> E2["Seleciona politica de beneficio (Fixo, Percentual, Progressivo ou Por Pontuacao)"]
        E2 --> E3["Informa custo base, foto e parametros da politica"]
        E4["Corrige parametros informados"] --> E3
    end

    subgraph Sistema["Sistema (MVC + Strategy)"]
        S1{"VantagemService delega validacao a CalculadoraBeneficio: parametros validos?"}
        S2["Fluxo alternativo: retorna HTTP 400 com mensagem da estrategia"]
        S3["Persiste Vantagem com tipoPolitica e parametrosPolitica"]

        S4{"Vantagem existe e esta ativa?"}
        S5["Fluxo alternativo: retorna HTTP 404 (Vantagem nao encontrada)"]
        S6["Bloqueia conta (PESSIMISTIC_WRITE) e inicia AplicacaoBeneficio (PENDENTE)"]
        S7["Monta ContextoBeneficio (custoBase, parametros, saldo, pontuacao e resgates anteriores)"]
        S8["CalculadoraBeneficio resolve estrategia e executa calcular(contexto)"]
        S9["AplicacaoBeneficio grava ResultadoBeneficio (CALCULADA)"]
        S10{"Saldo do aluno >= custoFinal?"}
        S11["Fluxo alternativo: AplicacaoBeneficio transita para REJEITADA, rollback e HTTP 400"]
        S12["Debita custoFinal e marca AplicacaoBeneficio como APLICADA"]
        S13["Persiste ResgateVantagem com snapshot imutavel e agenda e-mails com custo final"]
    end

    subgraph Aluno["Aluno"]
        A1["Consulta catalogo (ve custo original, desconto e custo final)"]
        A2["Solicita resgate da vantagem escolhida"]
        A3["Recebe cupom e comprovante com o beneficio aplicado"] --> A4(["Fim"])
        A5["Visualiza alerta de erro (404 ou saldo insuficiente)"] --> A6(["Fim alternativo"])
    end

    E3 --> S1
    S1 -- "Nao (parametros invalidos)" --> S2 --> E4
    S1 -- "Sim" --> S3 --> A1 --> A2 --> S4

    S4 -- "Nao" --> S5 --> A5
    S4 -- "Sim" --> S6 --> S7 --> S8 --> S9 --> S10

    S10 -- "Nao (saldo insuficiente)" --> S11 --> A5
    S10 -- "Sim" --> S12 --> S13 --> A3
```
