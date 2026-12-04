# Plano de Implementação — Políticas de Benefício (Padrão GoF Strategy)

> **Status:** implementado. Os diagramas integrados e atuais do Lab 05 estão em `Artefatos/lab05-modelos-atualizados.md` e `Artefatos/diagrama-classes-v3.md`; este documento preserva a especificação completa da funcionalidade **2.2 (Lab05S01 + implementação)**.

---

## 1. Problema de Projeto Identificado

Originalmente, a entidade `Vantagem` armazenava apenas `nome`, `descricao`, `fotoUrl`, `custoMoedas`, `ativa` e `empresa`, e o serviço `ResgateVantagemService` aplicava uma única regra fixa (débito integral de `custoMoedas`).

Ao introduzir políticas de benefício variadas (**fixo**, **percentual**, **progressivo** por histórico de resgates e **por pontuação** de mérito acumulado), surgem quatro problemas de projeto claros:

1. **Proliferação de condicionais (`if`/`switch`):** concentrar o cálculo e a validação de todas as políticas em `VantagemService` e `ResgateVantagemService` cria ramificações crescentes e dificulta a manutenção.
2. **Acoplamento entre regras de cálculo e fluxo de resgate:** o fluxo transacional (bloqueio de conta, débito, emissão de documento, notificação) não deve conhecer detalhes matemáticos de cada política.
3. **Impossibilidade de troca dinâmica via herança de entidade:** modelar políticas como subclasses de `Vantagem` impediria que uma empresa alterasse a política de uma vantagem já cadastrada sem recriar o registro no banco.
4. **Risco de retroatividade em resgates antigos:** alterar a política ou os parâmetros de uma vantagem no futuro não pode modificar o valor, o desconto ou a descrição de cupons, e-mails e extratos já emitidos.

---

## 2. Justificativa da Escolha do Padrão GoF — Strategy

Foi escolhido o padrão comportamental **Strategy** (`PoliticaBeneficio` + estratégias concretas + contexto `CalculadoraBeneficio`) pelos seguintes motivos:

- **Princípio Aberto/Fechado (OCP):** novas políticas de desconto podem ser adicionadas criando uma nova classe `@Component implements PoliticaBeneficio`, registrada automaticamente pelo Spring no mapa da `CalculadoraBeneficio`, sem modificar `VantagemService` nem `ResgateVantagemService`.
- **Princípio da Responsabilidade Única (SRP):** cada estratégia encapsula exclusivamente sua própria regra de validação de parâmetros (`validarParametros`) e seu algoritmo de cálculo (`calcular`), mantendo classes coesas e testáveis isoladamente.
- **Troca em tempo de execução sem alterar a entidade:** como `Vantagem` guarda apenas a configuração (`tipoPolitica` + `parametrosPolitica`) e delega o comportamento ao contexto `CalculadoraBeneficio`, a empresa pode alterar a política de uma vantagem existente a qualquer momento.
- **Preservação histórica via *snapshot*:** o resultado calculado (`ResultadoBeneficio`) é congelado no objeto embutido `AplicacaoBeneficio` dentro de `ResgateVantagem`, isolando completamente resgates passados de mudanças futuras na estratégia.

---

## 3. Responsabilidades Envolvidas

### 3.1 Responsabilidades dos Participantes (Atores e Camadas)

| Participante / Camada | Responsabilidade |
|---|---|
| **Empresa Parceira** | Selecionar o tipo de política de benefício e informar o custo base e os parâmetros correspondentes ao cadastrar ou editar uma vantagem. |
| **Aluno** | Consultar o catálogo já com a prévia do custo final/desconto calculado para o seu perfil e solicitar o resgate da vantagem. |
| **Camada View (`frontend/`)** | Exibir dinamicamente os campos de parâmetros por política (`vantagens.html`/`vantagens.js`) e apresentar preço original, desconto e custo final ao aluno (`resgatar-vantagens.html`/`resgatar-vantagens.js`). |
| **Camada Controller** | Receber requisições HTTP (`VantagemController`, `ResgateVantagemController`, `ExtratoController`) e retornar DTOs e códigos HTTP (`200`, `201`, `400`, `404`). |
| **Camada Service** | Orquestrar transações, bloqueio pessimista da conta, delegação à `CalculadoraBeneficio`, controle de estados de `AplicacaoBeneficio`, gravação do snapshot e agendamento de e-mails. |
| **Camada Strategy (`moedaEstudantil.beneficio`)** | Validar parâmetros específicos e executar o cálculo polimórfico do desconto conforme o contexto do aluno. |
| **Camada Repository / Model** | Persistir configuração da política em `Vantagem`, snapshot imutável em `ResgateVantagem` e fornecer métricas do aluno (total de resgates anteriores e pontuação acumulada). |

### 3.2 Componentes do Padrão Strategy (`moedaEstudantil.beneficio`)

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

## 4. Decisões Arquiteturais Definidas

1. **Pontuação em `BeneficioPorPontuacao`:** representa o **total acumulado de moedas já recebidas pelo aluno** (soma das entradas do tipo `ENVIO` em sua conta), refletindo mérito acadêmico mesmo após o aluno gastar moedas.
2. **Ciclo de vida `AplicacaoBeneficio`:** modelado como máquina de estados (`PENDENTE` → `CALCULADA` → `APLICADA` ou `REJEITADA`) e incorporado via `@Embedded` em `ResgateVantagem` quando `APLICADA`. Tentativas rejeitadas (ex.: saldo insuficiente) transitam para `REJEITADA` em memória e retornam HTTP `400` com rollback da transação, sem poluir a tabela de transações.
3. **Custo final mínimo:** nenhuma política pode gerar custo negativo ou gratuito; o piso mínimo do custo final é **1 moeda** (`Math.max(1, custoOriginal - desconto)`), com o desconto real ajustado para `custoOriginal - custoFinal`.

---

## 5. Integração com a Arquitetura MVC Existente

A solução integra-se à arquitetura MVC em camadas do projeto sem quebrar contratos existentes e colabora diretamente com os padrões **State** (`MaquinaEstadoResgate`) e **Factory Method** (`SeletorEmissorDocumento`) dentro do fluxo de resgate:

1. **Model & Repository:**
   - `Vantagem` armazena `tipoPolitica` (default `FIXO`) e `@Embedded ParametrosPoliticaBeneficio`.
   - `ResgateVantagem` incorpora `@Embedded AplicacaoBeneficio` como *snapshot* imutável.
   - `TransacaoRepository` fornece `countResgatesByAlunoId` e `somarMoedasRecebidasPorAlunoId` para compor o `ContextoBeneficio`.
2. **Cadastro/Edição de Vantagens (`VantagemController` → `VantagemService`):**
   - `POST` e `PUT /api/empresas/{empresaId}/vantagens` recebem `tipoPolitica` e parâmetros opcionais.
   - `VantagemService` delega a validação à `CalculadoraBeneficio.validar(...)`, eliminando regras específicas de política no serviço.
3. **Catálogo e Resgate (`ResgateVantagemController` → `ResgateVantagemService`):**
   - No catálogo (`GET /api/alunos/{alunoId}/vantagens`), `ResgateVantagemService` calcula a prévia personalizada via `CalculadoraBeneficio` e retorna `custoOriginal`, `custoMoedas` (custo final), `desconto`, `tipoPolitica` e `descricaoBeneficio` em `CatalogoVantagemDTO`.
   - No resgate (`POST /api/alunos/{alunoId}/resgates/{vantagemId}`), `ResgateVantagemService` conduz `AplicacaoBeneficio` por `PENDENTE` → `CALCULADA` → `APLICADA` (ou `REJEITADA`), debita `custoFinal`, emite o documento via Factory Method e transita o estado do resgate via State.
4. **E-mail e Extrato (`NotificacaoService` / `NotificacaoTemplates` / `ExtratoService`):**
   - `NotificacaoTemplates` inclui `custoFinal` e `descricaoAplicada` do `ResultadoBeneficio` nos e-mails enviados ao aluno e à empresa.
   - `ExtratoService` lê exclusivamente o snapshot salvo em `ResgateVantagem.getAplicacaoBeneficio()`, garantindo imutabilidade histórica.
5. **View (`frontend/` sincronizado com `src/main/resources/static/`):**
   - **Empresa (`vantagens.html`, `js/vantagens.js`, `js/vantagens-api.js`):** seletor de política, campos dinâmicos de parâmetros, validação no cliente e selo informativo no card.
   - **Aluno (`resgatar-vantagens.html`, `js/resgatar-vantagens.js`):** preço original riscado quando há desconto, custo final em destaque e resumo do benefício no modal de confirmação e no comprovante do cupom.

---

## 6. Diagramas UML

Os diagramas completos da funcionalidade estão documentados em `Artefatos/strategy-politicas-beneficio.md` e consolidados com os demais padrões em `Artefatos/lab05-modelos-atualizados.md` e `Artefatos/diagrama-classes-v3.md`:
- **Diagrama de Classes** do padrão Strategy e sua integração com MVC, `Vantagem` e `ResgateVantagem`.
- **Diagrama de Estados** de `AplicacaoBeneficio`: estados, eventos, condições de guarda e ações (`PENDENTE` → `CALCULADA` → `APLICADA` | `REJEITADA`).
- **Diagrama de Atividades** com raias (`Empresa Parceira`, `Aluno`, `Sistema`), decisões e fluxos alternativos.

---

## 7. Plano de Testes

- Testes unitários das 4 estratégias (`BeneficioFixo`, `BeneficioPercentual`, `BeneficioProgressivo`, `BeneficioPorPontuacao`) e da `CalculadoraBeneficio` (`PoliticaBeneficioTest`).
- Testes de máquina de estados da `AplicacaoBeneficio` (transições válidas e inválidas).
- Testes em `VantagemServiceTest` validando cadastro/edição com políticas válidas e rejeição de parâmetros inválidos.
- Testes em `ResgateVantagemServiceTest` cobrindo cálculo por estratégia, rejeição por saldo insuficiente, snapshot imutável após alteração posterior da política da vantagem e e-mail com custo final.
- Testes em `NotificacaoServiceTest` validando uso do custo e descrição do snapshot.
- Testes JS (`node --test frontend/js/resgatar-vantagens.test.js`) e suíte Maven (`.\mvnw.cmd test`).
