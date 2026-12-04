# Ciclo de vida do resgate com State

## Objetivo

Completar a terceira funcionalidade exigida pelo Lab 05: controlar o ciclo de vida de `ResgateVantagem` com o padrão GoF State, integrado ao MVC existente.

## Escopo

- Persistir em cada resgate um dos estados `SOLICITADO`, `AGUARDANDO_UTILIZACAO`, `CONFIRMADO`, `CANCELADO` ou `EXPIRADO`.
- Criar uma implementação de `EstadoResgate` para cada estado. Cada implementação declara somente as transições válidas.
- Ao resgatar, registrar `SOLICITADO` e avançar para `AGUARDANDO_UTILIZACAO` após a emissão do documento.
- Permitir que a empresa responsável confirme o uso e que o aluno proprietário cancele um resgate ainda aguardando utilização.
- Expirar um resgate aguardando utilização quando sua validade já tiver terminado, antes de qualquer transição ou consulta individual.
- Expor o estado atual em um DTO e em endpoints REST de consulta e transição.

## Arquitetura

`ResgateVantagemService` continua como aplicação/MVC Service e valida aluno, empresa e existência do resgate. `MaquinaEstadoResgate` seleciona a classe State pelo estado persistido e solicita a transição. O próprio `ResgateVantagem` guarda apenas o enum persistente; classes State não são entidades JPA.

Endpoints mínimos:

- `GET /api/resgates/{resgateId}`: consulta estado e dados principais.
- `POST /api/alunos/{alunoId}/resgates/{resgateId}/cancelar`: cancelamento pelo proprietário.
- `POST /api/empresas/{empresaId}/resgates/{resgateId}/confirmar`: confirmação pela empresa responsável.

Falhas de autorização retornam `403`, recurso inexistente retorna `404` e transição inválida retorna `409`.

## Dados e compatibilidade

A nova coluna `status_resgate` é preenchida por padrão com `AGUARDANDO_UTILIZACAO` para registros antigos. Novos resgates percorrem explicitamente `SOLICITADO -> AGUARDANDO_UTILIZACAO`. A API de criação permanece compatível; o DTO apenas ganha `resgateId` e `status`.

## Testes

- Testes unitários da máquina State cobrem transições válidas, estado terminal e expiração.
- Testes do serviço cobrem o estado criado, propriedade do aluno e vínculo da empresa.
- A suíte Maven e os testes JavaScript existentes devem permanecer verdes.

## Documentação visual

Um documento Mermaid passa a ser a fonte atual dos diagramas do Lab 05: classes/MVC, estados e atividades das três funcionalidades, sequência do resgate, ER e implantação. PDFs anteriores permanecem no histórico e serão identificados como versões antigas.
