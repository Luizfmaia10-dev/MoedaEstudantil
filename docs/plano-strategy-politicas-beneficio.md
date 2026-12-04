# Plano de Implementação — Políticas de Benefício (Padrão GoF Strategy)

> **Status:** implementado. Os diagramas integrados e atuais do Lab 05 estão em `Artefatos/lab05-modelos-atualizados.md`; este arquivo preserva a especificação detalhada da funcionalidade 2.2.

## 1. Contexto e Objetivo

Atualmente, a entidade `Vantagem` possui apenas `nome`, `descricao`, `fotoUrl`, `custoMoedas`, `ativa` e `empresa`, aplicando uma regra única (débito integral de `custoMoedas`) em `ResgateVantagemService`.

O objetivo é aplicar o padrão comportamental **Strategy** para encapsular diferentes políticas de cálculo de benefício sob uma interface comum (`PoliticaBeneficio`), permitindo que:
- a empresa parceira escolha a política e configure seus parâmetros ao cadastrar/editar uma vantagem;
- `ResgateVantagemService` delegue o cálculo à estratégia correspondente via `CalculadoraBeneficio`, sem condicionais (`if`/`switch`) crescentes;
- o resultado calculado seja persistido como um **snapshot imutável** (`AplicacaoBeneficio`) no `ResgateVantagem`, garantindo que alterações futuras na política da vantagem nunca modifiquem cupons, e-mails ou extratos antigos.

---

## 2. Decisões Arquiteturais Definidas

1. **Pontuação em `BeneficioPorPontuacao`:** representa o **total acumulado de moedas já recebidas pelo aluno** (soma das entradas do tipo `ENVIO` em sua conta), refletindo mérito acadêmico mesmo após o aluno gastar moedas.
2. **Ciclo de vida `AplicacaoBeneficio`:** modelado como máquina de estados (`PENDENTE` → `CALCULADA` → `APLICADA` ou `REJEITADA`) e incorporado via `@Embedded` em `ResgateVantagem` quando `APLICADA`. Tentativas rejeitadas (ex.: saldo insuficiente) transitam para `REJEITADA` em memória e retornam HTTP `400` com rollback da transação, sem poluir a tabela de transações.
3. **Custo final mínimo:** nenhuma política pode gerar custo negativo ou gratuito; o piso mínimo do custo final é **1 moeda** (`Math.max(1, custoOriginal - desconto)`), com o desconto real ajustado para `custoOriginal - custoFinal`.

---

## 3. Arquitetura do Padrão Strategy (`moedaEstudantil.beneficio`)

| Classe / Interface | Papel GoF | Responsabilidade |
|---|---|---|
| `TipoPoliticaBeneficio` | Enum | `FIXO`, `PERCENTUAL`, `PROGRESSIVO`, `POR_PONTUACAO`. |
| `ParametrosPoliticaBeneficio` | `@Embeddable` | Parâmetros persistidos em `Vantagem`: `valorDesconto`, `percentualPorResgate`, `percentualMaximo`, `pontuacaoMinima`. |
| `ContextoBeneficio` | Value Object (`record`) | Dados de entrada do cálculo: `custoBase`, `parametros`, `saldoAluno`, `pontuacaoAluno`, `resgatesAnterioresAluno`. |
| `ResultadoBeneficio` | Value Object (`record`) | Saída do cálculo: `custoOriginal`, `custoFinal`, `desconto`, `tipoPolitica`, `descricaoAplicada`. |
| `PoliticaBeneficio` | **Strategy** (interface) | `tipo()`, `validarParametros(ParametrosPoliticaBeneficio, int custoBase)` e `calcular(ContextoBeneficio)`. |
| `BeneficioFixo` | **ConcreteStrategy** | Desconto fixo em moedas (`0` a `custoBase - 1`). Default `0` garante retrocompatibilidade. |
| `BeneficioPercentual` | **ConcreteStrategy** | Desconto percentual fixo (`1%` a `90%`) sobre o `custoBase`. |
| `BeneficioProgressivo` | **ConcreteStrategy** | Desconto cresce por resgate anterior do aluno: `min(percentualMaximo, resgatesAnteriores * percentualPorResgate)`. |
| `BeneficioPorPontuacao` | **ConcreteStrategy** | Aplica desconto percentual (`valorDesconto`) caso `pontuacaoAluno >= pontuacaoMinima`; caso contrário, desconto `0`. |
| `CalculadoraBeneficio` | **Context** | Mantém o registro polimórfico (`Map<TipoPoliticaBeneficio, PoliticaBeneficio>`) injetado pelo Spring e permite configurar/trocar estratégia sem `if`/`switch`. |
| `StatusAplicacaoBeneficio` | Enum | Estados `PENDENTE`, `CALCULADA`, `APLICADA`, `REJEITADA`. |
| `AplicacaoBeneficio` | `@Embeddable` | Controla transições válidas da máquina de estados e armazena o snapshot imutável no `ResgateVantagem`. |

---

## 4. Integração no Backend

1. **Entidades e Repositórios:**
   - `Vantagem`: adicionar `tipoPolitica` (default `FIXO`) e `@Embedded ParametrosPoliticaBeneficio parametrosPolitica`.
   - `ResgateVantagem`: adicionar `@Embedded AplicacaoBeneficio aplicacaoBeneficio`.
   - `TransacaoRepository`: adicionar consultas para contar resgates anteriores do aluno (`countResgatesByAlunoId`) e somar moedas recebidas via `Envio` (`somarMoedasRecebidasPorAlunoId`).
2. **Cadastro/Edição de Vantagens (`VantagemService` / `VantagemController` / `VantagemDTO`):**
   - Aceitar `tipoPolitica`, `valorDesconto`, `percentualPorResgate`, `percentualMaximo` e `pontuacaoMinima` no `POST` e `PUT /api/empresas/{empresaId}/vantagens`.
   - Delegar a validação à `CalculadoraBeneficio.validar(...)`.
3. **Catálogo e Resgate (`ResgateVantagemService` / `CatalogoVantagemDTO` / `ResgateResultadoDTO`):**
   - No catálogo (`GET /api/alunos/{alunoId}/vantagens`), calcular o benefício personalizado para o aluno via `CalculadoraBeneficio` e retornar `custoOriginal`, `custoMoedas` (custo final), `desconto`, `tipoPolitica` e `descricaoBeneficio`.
   - No resgate (`POST /api/alunos/{alunoId}/resgates/{vantagemId}`), conduzir `AplicacaoBeneficio` por `PENDENTE` → `CALCULADA` → `APLICADA` (ou `REJEITADA` se saldo insuficiente), debitar `custoFinal` e gravar o snapshot no `ResgateVantagem`.
4. **E-mail e Extrato:**
   - `NotificacaoTemplates` e `NotificacaoService`: utilizar o `custoFinal` e a `descricaoBeneficio` do snapshot do resgate.
   - `ExtratoService`: exibir a descrição do benefício gravada no snapshot de `ResgateVantagem`, preservando o histórico mesmo se a política da vantagem mudar depois.
5. **Carga Inicial (`data.sql`):**
   - Garantir `tipo_politica = 'FIXO'` nas vantagens existentes e incluir exemplos com `PERCENTUAL`, `PROGRESSIVO` e `POR_PONTUACAO`.

---

## 5. Frontend (sincronizado com `src/main/resources/static/`)

- **Empresa (`vantagens.html`, `js/vantagens.js`, `js/vantagens-api.js`):**
  - Seletor de política no modal de criação/edição e exibição condicional dos parâmetros conforme a política escolhida.
  - Badge descritivo da política configurada no card de cada vantagem.
- **Aluno (`resgatar-vantagens.html`, `js/resgatar-vantagens.js`):**
  - Exibir preço original riscado quando houver desconto, custo final em destaque e descrição do benefício aplicado no card, no modal de confirmação e na tela de sucesso com o cupom.

---

## 6. Diagramas UML

Criar `Artefatos/strategy-politicas-beneficio.md` com diagramas Mermaid:
- **Diagrama de Classes** do padrão Strategy e sua integração com `Vantagem` e `ResgateVantagem`.
- **Diagrama de Estado** de `AplicacaoBeneficio`: `PENDENTE` → `CALCULADA` → `APLICADA` ou `REJEITADA`.
- **Diagrama de Atividade**: empresa seleciona política → informa parâmetros → sistema valida → aluno resgata → estratégia calcula → resultado é persistido (ou rejeitado).

---

## 7. Plano de Testes

- Testes unitários das 4 estratégias (`BeneficioFixo`, `BeneficioPercentual`, `BeneficioProgressivo`, `BeneficioPorPontuacao`) e da `CalculadoraBeneficio`.
- Testes de máquina de estados da `AplicacaoBeneficio` (transições válidas e inválidas).
- Testes em `VantagemServiceTest` validando cadastro/edição com políticas válidas e rejeição de parâmetros inválidos.
- Testes em `ResgateVantagemServiceTest` cobrindo cálculo por estratégia, rejeição por saldo insuficiente, snapshot imutável após alteração posterior da política da vantagem e e-mail com custo final.
- Testes em `ExtratoServiceTest` confirmando que o extrato lê o snapshot do resgate.
- Testes JS (`node --test frontend/js/resgatar-vantagens.test.js`) e suíte Maven (`.\mvnw.cmd test`).
