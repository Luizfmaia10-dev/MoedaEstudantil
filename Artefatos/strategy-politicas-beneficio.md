# Padrão GoF Strategy — Políticas de Benefício

> Diagrama específico da funcionalidade 2.2. Para a visão integrada e atual do Lab 05, consulte `lab05-modelos-atualizados.md`.

Documentação visual da aplicação do padrão **Strategy** ao cálculo de benefícios em vantagens do Sistema de Moeda Estudantil, contendo os diagramas de **Classes**, **Estado** (`AplicacaoBeneficio`) e **Atividade**.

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

## 2. Diagrama de Estado — `AplicacaoBeneficio`

Ciclo de vida da aplicação de uma política de benefício durante o resgate de uma vantagem:

```mermaid
stateDiagram-v2
    [*] --> PENDENTE : Resgate iniciado (AplicacaoBeneficio.pendente)

    PENDENTE --> CALCULADA : Estrategia executa calcular(contexto) / registrarCalculo(resultado)
    PENDENTE --> REJEITADA : Falha antes do calculo / rejeitar(motivo)

    CALCULADA --> APLICADA : Saldo suficiente, debito confirmado e snapshot salvo / aplicar()
    CALCULADA --> REJEITADA : Saldo insuficiente para custoFinal / rejeitar(motivo)

    APLICADA --> [*] : Cupom emitido e snapshot imutavel preservado
    REJEITADA --> [*] : Rollback da transacao e HTTP 400 retornado
```

---

## 3. Diagrama de Atividade — Configuração e Resgate com Política de Benefício

```mermaid
flowchart TD
    Inicio(["Inicio"]) --> SelPol["Empresa seleciona politica de beneficio (Fixo, Percentual, Progressivo ou Por Pontuacao)"]
    SelPol --> InfParams["Empresa informa custo base e parametros da politica"]
    InfParams --> Valida{"CalculadoraBeneficio valida parametros pela estrategia?"}

    Valida -- "Nao" --> ErroVal["Sistema retorna erro 400 com mensagem da politica"]
    ErroVal --> InfParams

    Valida -- "Sim" --> SalvaVant["Sistema persiste Vantagem com tipoPolitica e parametrosPolitica"]
    SalvaVant --> AlunoAcessa["Aluno consulta catalogo e solicita resgate da vantagem"]
    AlunoAcessa --> CriaApp["ResgateVantagemService inicia AplicacaoBeneficio (PENDENTE)"]
    CriaApp --> MontaCtx["Monta ContextoBeneficio (custoBase, parametros, saldo, pontuacao e resgates anteriores)"]
    MontaCtx --> Calc["CalculadoraBeneficio resolve estrategia e executa calcular(contexto)"]
    Calc --> EstadoCalc["AplicacaoBeneficio registra ResultadoBeneficio (CALCULADA)"]
    EstadoCalc --> ChecaSaldo{"Saldo do aluno >= custoFinal?"}

    ChecaSaldo -- "Nao" --> Rejeita["AplicacaoBeneficio transita para REJEITADA e rollback (HTTP 400)"]
    Rejeita --> FimRej(["Fim (Resgate rejeitado)"])

    ChecaSaldo -- "Sim" --> Debita["Debita custoFinal da conta do aluno e marca AplicacaoBeneficio como APLICADA"]
    Debita --> Persiste["Persiste ResgateVantagem com snapshot imutavel e codigo do cupom"]
    Persiste --> Email["Agenda notificacao por e-mail ao aluno e a empresa com o custo final do snapshot"]
    Email --> FimOk(["Fim (Cupom emitido)"])
```
