# Funcionalidade 2.4 — Documentos de Resgate Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Implementar integralmente a emissão de cupons, comprovantes e vouchers descrita em `docs/padroes-de-projeto-2.4-luizin.md` e atualizar esse documento para refletir o código entregue.

**Architecture:** O resgate delegará a criação do documento a um Factory Method selecionado pela categoria persistida da vantagem. O documento emitido será salvo como snapshot na mesma transação, devolvido pela API e usado diretamente pelas notificações, preservando o conteúdo histórico.

**Tech Stack:** Java 21, Spring Boot 4.1, Spring Data JPA, JUnit 5, Mockito, HTML/CSS/JavaScript e Node test runner.

**Spec:** `docs/padroes-de-projeto-2.4-luizin.md`

## Global Constraints

- Categorias: `RESTAURANTE`, `MENSALIDADE` e `PRODUTO`.
- Documentos: `CUPOM_RESTAURANTE`, `COMPROVANTE_MENSALIDADE` e `VOUCHER_PRODUTO`.
- O endpoint de resgate permanece `POST /api/alunos/{alunoId}/resgates/{vantagemId}`.
- Não criar PDF, microserviço, tabela por documento ou dependência nova.
- Vantagens sem categoria devem ser interpretadas como `PRODUTO` para compatibilidade.
- Manter sincronizados `frontend/` e `demo (2)/demo/src/main/resources/static/`.

---

### Task 1: Modelo persistente e contratos da API

**Files:**
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/model/CategoriaVantagem.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/model/TipoDocumentoResgate.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/model/Vantagem.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/model/ResgateVantagem.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/dto/VantagemDTO.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/dto/CatalogoVantagemDTO.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/dto/ResgateResultadoDTO.java`
- Test: `demo (2)/demo/src/test/java/moedaEstudantil/service/VantagemServiceTest.java`

**Interfaces:**
- Produces: `Vantagem#getCategoriaEfetiva()`, campos de snapshot em `ResgateVantagem` e respostas JSON com categoria/documento.

- [ ] Escrever testes que exijam categoria obrigatória na criação/edição e fallback `PRODUTO` para registros antigos.
- [ ] Executar os testes e confirmar falha pela ausência do novo contrato.
- [ ] Criar enums, campos JPA, getters/setters e DTOs mínimos.
- [ ] Atualizar serviço/controlador de vantagem e `data.sql`.
- [ ] Executar os testes de vantagem até passarem.

### Task 2: Factory Method dos documentos

**Files:**
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/DocumentoResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/ContextoDocumentoResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/EmissorDocumentoResgate.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/CupomRestaurante.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/ComprovanteMensalidade.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/VoucherProduto.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/EmissorCupomRestaurante.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/EmissorComprovanteMensalidade.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/EmissorVoucherProduto.java`
- Create: `demo (2)/demo/src/main/java/moedaEstudantil/service/documento/SeletorEmissorDocumento.java`
- Test: `demo (2)/demo/src/test/java/moedaEstudantil/service/documento/EmissorDocumentoResgateTest.java`

**Interfaces:**
- Consumes: categoria, resgate, aluno, vantagem, benefício e validade.
- Produces: `DocumentoResgate` com código, tipo, resgate, validade, título e conteúdo imutáveis.

- [ ] Escrever testes dos três produtos, formato/uniquidade do código, validação do contexto e categoria ausente.
- [ ] Executar os testes e confirmar falha pela ausência das classes.
- [ ] Implementar o template method `emitir` e o factory method `criarDocumento` nos três emissores.
- [ ] Implementar o seletor por mapa de beans Spring, rejeitando duplicidade ou categoria ausente.
- [ ] Executar os testes dos emissores até passarem.

### Task 3: Resgate transacional, snapshot e e-mails

**Files:**
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/service/ResgateVantagemService.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/service/NotificacaoService.java`
- Modify: `demo (2)/demo/src/main/java/moedaEstudantil/email/NotificacaoTemplates.java`
- Modify: `demo (2)/demo/src/test/java/moedaEstudantil/service/ResgateVantagemServiceTest.java`
- Modify: `demo (2)/demo/src/test/java/moedaEstudantil/service/NotificacaoServiceTest.java`

**Interfaces:**
- Consumes: `SeletorEmissorDocumento` e `DocumentoResgate`.
- Produces: resgate persistido com snapshot e mensagens contendo exatamente o documento emitido.

- [ ] Escrever testes que exijam dois salvamentos do mesmo resgate, snapshot, resposta completa e e-mails consistentes.
- [ ] Executar os testes e confirmar as falhas esperadas.
- [ ] Substituir o UUID fixo pela seleção do emissor, salvar o resgate preliminar e completar o snapshot.
- [ ] Alterar notificações/templates para consumir `DocumentoResgate`.
- [ ] Executar testes de serviço e integração até passarem.

### Task 4: Cadastro e apresentação no frontend

**Files:**
- Modify: `frontend/vantagens.html`
- Modify: `frontend/js/vantagens.js`
- Modify: `frontend/js/vantagens-api.js`
- Modify: `frontend/js/resgatar-vantagens.js`
- Modify: `frontend/js/vantagens-api.test.js`
- Modify: `frontend/js/resgatar-vantagens.test.js`
- Mirror: `demo (2)/demo/src/main/resources/static/`

**Interfaces:**
- Consumes: categoria no cadastro e campos completos de `ResgateResultadoDTO`.
- Produces: formulário obrigatório e modal de sucesso com tipo, validade e conteúdo.

- [ ] Escrever testes JavaScript para multipart com categoria e apresentação segura do documento.
- [ ] Executar os testes e confirmar falha pelo contrato antigo.
- [ ] Adicionar o seletor de categoria, envio no multipart e apresentação do documento.
- [ ] Espelhar os arquivos alterados na pasta estática do Spring.
- [ ] Executar todos os testes JavaScript.

### Task 5: Documentação e verificação final

**Files:**
- Modify: `docs/padroes-de-projeto-2.4-luizin.md`
- Modify: `README.md` somente se o contrato de execução exigir.

**Interfaces:**
- Produces: documentação coerente com nomes, campos, fluxo e diagramas efetivamente entregues.

- [ ] Comparar cada critério de aceitação do documento com o diff.
- [ ] Atualizar linguagem futura, diagramas e tabelas para o estado implementado.
- [ ] Executar `./mvnw.cmd test` no backend.
- [ ] Executar a suíte Node em `frontend/`.
- [ ] Executar `./mvnw.cmd package -DskipTests` para validar o build.
- [ ] Revisar `git diff`, confirmar que somente arquivos da funcionalidade foram alterados, commitar e enviar `lab5` para `origin`.
