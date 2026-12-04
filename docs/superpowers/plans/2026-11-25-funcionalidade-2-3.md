# Funcionalidade 2.3 — ciclo de vida do resgate

> Documento corrigido em 04/12/2026. A versão anterior tratava do CRUD de vantagens e descrevia estados que não existiam no sistema.

## Requisito

Controlar um resgate desde a solicitação até sua confirmação, cancelamento ou expiração:

- `SOLICITADO`: criado após o débito e antes da emissão;
- `AGUARDANDO_UTILIZACAO`: documento emitido e disponível;
- `CONFIRMADO`: empresa responsável confirmou o uso;
- `CANCELADO`: aluno proprietário cancelou antes do uso;
- `EXPIRADO`: validade terminou antes da confirmação.

## Padrão escolhido: State

`EstadoResgate` define o contrato de transição. `MaquinaEstadoResgate` mantém uma implementação para cada comportamento:

- `EstadoSolicitado` aceita somente `DOCUMENTO_EMITIDO`;
- `EstadoAguardandoUtilizacao` aceita `CONFIRMAR`, `CANCELAR` e `EXPIRAR`;
- `EstadoTerminal` representa confirmado, cancelado e expirado e rejeita qualquer novo evento.

Essa estrutura mantém as regras fora do controller e evita condicionais espalhadas pelo serviço. O enum `StatusResgate` é apenas a representação persistida do estado.

## Integração MVC

| Camada | Participante | Responsabilidade |
|---|---|---|
| Controller | `ResgateVantagemController` | Criar e cancelar resgate |
| Controller | `EstadoResgateController` | Consultar e confirmar |
| Service | `ResgateVantagemService` | Validar aluno/empresa, validade e transação |
| State | `MaquinaEstadoResgate` | Aplicar somente transições permitidas |
| Repository | `TransacaoRepository` | Carregar o resgate com bloqueio pessimista |
| Model | `ResgateVantagem` | Persistir `status_resgate` e snapshots |

## Contrato HTTP

- `GET /api/resgates/{resgateId}`;
- `POST /api/alunos/{alunoId}/resgates/{resgateId}/cancelar`;
- `POST /api/empresas/{empresaId}/resgates/{resgateId}/confirmar`.

Erros: `403` para ator incorreto, `404` para resgate inexistente e `409` para transição inválida.

## Expiração

A validade já emitida pela funcionalidade 2.4 é reutilizada. Ao consultar ou tentar alterar um resgate aguardando utilização, o serviço compara `dataValidadeDocumento` com o instante atual e solicita a transição `EXPIRAR` quando necessário.

## Evidências

- Implementação: `demo (2)/demo/src/main/java/moedaEstudantil/resgate/`.
- Testes: `MaquinaEstadoResgateTest` e `ResgateVantagemServiceTest`.
- Diagramas atualizados: `Artefatos/lab05-modelos-atualizados.md`.
