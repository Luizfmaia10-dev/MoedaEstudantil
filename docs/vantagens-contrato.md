# Contrato da gestão de vantagens

## Escopo

Uma empresa autenticada gerencia somente as vantagens próprias e ativas. A identificação usada pela tela vem da sessão (`perfil=EMPRESA`); `empresaId` na URL é aceito apenas para compatibilidade com links antigos.

## Endpoints

| Método | Rota | Corpo | Resposta |
|---|---|---|---|
| GET | `/api/empresas/{empresaId}/vantagens` | — | `200` com vantagens ativas da empresa |
| GET | `/api/empresas/{empresaId}/vantagens/{id}` | — | `200` ou `404` |
| POST | `/api/empresas/{empresaId}/vantagens` | multipart: `nome`, `descricao`, `custoMoedas`, `foto` | `201` ou `400`/`404` |
| PUT | `/api/empresas/{empresaId}/vantagens/{id}` | multipart: `nome`, `descricao`, `custoMoedas`, `foto` opcional | `200` ou `400`/`404` |
| DELETE | `/api/empresas/{empresaId}/vantagens/{id}` | — | `204` ou `404` |

Nome e descrição não podem ser vazios; custo deve ser inteiro maior que zero. A foto é obrigatória no cadastro, deve ser JPG, PNG, WEBP ou GIF e ter até 5 MB. Na edição, a ausência de foto preserva a anterior.

O `DELETE` altera apenas `ativa` para `false`. A linha da vantagem e suas referências em `ResgateVantagem` continuam no banco; por isso ela deixa de aparecer no catálogo ativo sem quebrar o histórico.

## Responsabilidades e padrões

- `VantagemController`: transporte HTTP e códigos de resposta.
- `VantagemService`: fachada do caso de uso; valida dados, verifica propriedade, coordena storage e persistência.
- `VantagemRepository`: consultas JPA e filtro de vantagens ativas.
- `ArquivoStorageService`: valida e armazena imagens com nome UUID seguro.
- `Vantagem`: estado persistido, incluindo a exclusão lógica.
- `PoliticaBeneficio`/Strategy: extensão futura para cálculo de benefícios; não faz parte deste cadastro.

## Diagramas

### Estados

```mermaid
stateDiagram-v2
    [*] --> RASCUNHO: formulário iniciado
    RASCUNHO --> ATIVA: validação + foto + persistência
    RASCUNHO --> RASCUNHO: erro de validação/upload
    ATIVA --> EDITADA: empresa envia atualização
    EDITADA --> ATIVA: validação e persistência concluídas
    EDITADA --> ATIVA: erro; versão anterior preservada
    ATIVA --> INATIVA: DELETE lógico
    INATIVA --> [*]
```

### Atividades

```mermaid
flowchart TD
    A[Empresa abre gestão] --> B[Preenche dados]
    B --> C{Dados válidos?}
    C -- Não --> D[Exibe erro]
    D --> B
    C -- Sim --> E[Valida empresa e propriedade]
    E --> F{Encontrada?}
    F -- Não --> G[404]
    F -- Sim --> H[Valida e salva foto]
    H --> I{Upload OK?}
    I -- Não --> J[Erro sem persistir vantagem]
    I -- Sim --> K[Persiste vantagem ativa]
    K --> L[Atualiza lista e confirma]
```
