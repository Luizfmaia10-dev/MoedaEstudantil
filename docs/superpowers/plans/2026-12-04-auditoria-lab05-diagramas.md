# Lab 05 State e diagramas — plano de implementação

> **For Codex:** REQUIRED SUB-SKILL: Use test-driven-development to execute this plan task by task.

**Goal:** Completar a funcionalidade 2.3 com State e alinhar todos os modelos atuais do Lab 05 ao código das funcionalidades 2.2, 2.3 e 2.4.

**Architecture:** Persistir apenas um enum no resgate e delegar as transições a classes State sem estado. Manter validação de atores e persistência em `ResgateVantagemService`, reaproveitando o documento e a validade já gerados no fluxo 2.4.

**Tech Stack:** Java 21, Spring Boot, Spring Data JPA, JUnit 5, Mockito e Mermaid.

---

### Task 1: Especificar o ciclo State com testes

**Files:**
- Create: `demo (2)/demo/src/test/java/moedaEstudantil/resgate/MaquinaEstadoResgateTest.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/resgate/StatusResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/resgate/EventoResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/resgate/EstadoResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/resgate/MaquinaEstadoResgate.java`

1. Escrever testes para emissão, confirmação, cancelamento, expiração e transição inválida.
2. Executar somente o novo teste e confirmar falha por classes ausentes.
3. Implementar as cinco classes State como implementações internas mínimas da máquina.
4. Executar o teste e confirmar sucesso.

### Task 2: Integrar State ao resgate e ao MVC

**Files:**
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/model/ResgateVantagem.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/repository/TransacaoRepository.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/dto/ResgateResultadoDTO.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/dto/EstadoResgateDTO.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/service/ResgateVantagemService.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/controller/ResgateVantagemController.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/controller/EstadoResgateController.java`
- Modify: `demo (2)/demo/src/test/java/moedaEstudantil/service/ResgateVantagemServiceTest.java`

1. Escrever testes do serviço para estado inicial, confirmação, cancelamento, expiração e autorização.
2. Executar os testes e confirmar as falhas esperadas.
3. Adicionar o campo persistente e as consultas tipadas de resgate.
4. Implementar os métodos do serviço e endpoints mínimos.
5. Executar os testes focados e depois toda a suíte Maven.

### Task 3: Consolidar diagramas e especificação

**Files:**
- Create: `Artefatos/README.md`
- Create: `Artefatos/lab05-modelos-atualizados.md`
- Modify: `docs/plano-strategy-politicas-beneficio.md`
- Replace: `docs/superpowers/plans/2026-11-25-funcionalidade-2-3.md`
- Modify: `docs/padroes-de-projeto-2.4-luizin.md`

1. Documentar quais diagramas são históricos e qual arquivo é a fonte atual.
2. Criar diagramas Mermaid de classe/MVC, estados, atividades, sequência, ER e implantação com nomes reais do código.
3. Corrigir as três especificações técnicas para apontarem ao conjunto de modelos consolidado.
4. Validar a sintaxe Mermaid e revisar visualmente as renderizações.

### Task 4: Verificar e publicar modularmente

1. Executar a suíte Maven completa.
2. Executar todos os testes JavaScript.
3. Revisar o diff contra os requisitos do PDF e procurar inconsistências de nomes entre código e diagramas.
4. Criar commits separados para design/plano, State/MVC e modelos/documentação.
5. Enviar a branch local `lab5` para `origin/lab5`.
