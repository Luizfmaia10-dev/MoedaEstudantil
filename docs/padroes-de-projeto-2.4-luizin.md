# Funcionalidade 2.4 - Luizin

> **Status:** implementado. A visão integrada e atual dos diagramas do Lab 05 está em `Artefatos/lab05-modelos-atualizados.md`; este arquivo preserva o detalhamento da funcionalidade 2.4.

## Emissão de cupons e comprovantes de resgate - Factory Method

Este documento registra a implementação da funcionalidade 2.4 da Release 3. O sistema emite documentos diferentes conforme a categoria da vantagem, integrado ao fluxo atual de resgate, à arquitetura MVC, à fila persistente de e-mails e às telas da empresa e do aluno.

## 1. Requisito

A seção 2.4 do enunciado exige a emissão de diferentes documentos conforme a vantagem resgatada:

- restaurante: cupom com código, desconto e instruções de uso;
- mensalidade: comprovante com código, valor do benefício e identificação do aluno;
- produto: voucher com código, identificação do produto e instruções de retirada.

Todos os documentos compartilham geração de código, identificação do resgate e conteúdo para envio por e-mail, mas possuem dados e textos específicos. O sistema deve selecionar o mecanismo de criação adequado sem concentrar a instanciação em uma classe com condicionais extensas.

## 2. Problema resolvido

Antes desta implementação, [`ResgateVantagemService`](<../demo (2)/demo/src/main/java/moedaEstudantil/service/ResgateVantagemService.java>) criava sempre o mesmo tipo de código:

```java
String codigo = "CUPOM-" + UUID.randomUUID().toString().replace("-", "")
        .substring(0, 8).toUpperCase();
```

Agora o serviço delega a criação ao emissor registrado para a categoria, persiste o documento como snapshot em `ResgateVantagem`, devolve-o em `ResgateResultadoDTO` e o envia ao aluno e à empresa por meio de `NotificacaoService`.

Adicionar restaurante, mensalidade e produto diretamente ao serviço criaria os seguintes problemas:

| Problema | Consequência |
| --- | --- |
| `if` ou `switch` por categoria dentro do resgate | O serviço passaria a conhecer a construção de todos os documentos. |
| Responsabilidades misturadas | Débito, persistência, cupom, textos e notificações ficariam na mesma classe. |
| Alteração frequente | Cada novo documento exigiria modificar o fluxo principal de resgate. |
| Testes acoplados | Para testar o texto de um cupom seria necessário preparar todo o resgate e seus repositórios. |
| Histórico instável | Se o documento fosse remontado com dados atuais, alterações na vantagem poderiam mudar um comprovante antigo. |

## 3. Padrão escolhido: Factory Method

Factory Method define uma operação comum para criação de objetos e permite que criadores concretos escolham qual produto concreto será instanciado.

Na funcionalidade 2.4:

- `DocumentoResgate` é o produto comum;
- `CupomRestaurante`, `ComprovanteMensalidade` e `VoucherProduto` são os produtos concretos;
- `EmissorDocumentoResgate` define o fluxo comum de emissão e o método fábrica;
- cada emissor concreto cria o documento da sua categoria;
- `SeletorEmissorDocumento` localiza o emissor registrado para a categoria da vantagem.

O padrão é adequado porque a variação principal está na criação do documento. O fluxo de resgate apenas solicita uma emissão e trabalha com a interface `DocumentoResgate`, sem conhecer a classe concreta.

### 3.1 Alternativas descartadas

| Alternativa | Motivo da rejeição |
| --- | --- |
| `switch` em `ResgateVantagemService` | Mantém a lógica de criação centralizada e cresce a cada novo tipo. |
| Uma única classe `Cupom` com muitos campos opcionais | Produz objetos parcialmente preenchidos e não representa as diferenças entre os documentos. |
| Strategy | É apropriado para algoritmos intercambiáveis, como o cálculo da seção 2.2. Aqui a necessidade principal é criar produtos de classes diferentes. |
| Abstract Factory | Criaria famílias inteiras de objetos relacionados, algo que o requisito não exige. |
| Builder | Ajuda a montar um objeto complexo, mas não resolve sozinho a escolha entre diferentes tipos de documento. |

## 4. Responsabilidades

| Elemento | Papel | Responsabilidade |
| --- | --- | --- |
| `CategoriaVantagem` | Identificação | Enum com `RESTAURANTE`, `MENSALIDADE` e `PRODUTO`. |
| `TipoDocumentoResgate` | Identificação | Enum com `CUPOM_RESTAURANTE`, `COMPROVANTE_MENSALIDADE` e `VOUCHER_PRODUTO`. |
| `ContextoDocumentoResgate` | Entrada | Dados imutáveis do resgate já identificado, aluno, vantagem, empresa, benefício aplicado e validade definida pelo ciclo do resgate. |
| `DocumentoResgate` | Product | Contrato comum para código, tipo, identificação do resgate, validade, título e conteúdo. |
| `CupomRestaurante` | ConcreteProduct | Apresenta desconto e instruções de uso no restaurante. |
| `ComprovanteMensalidade` | ConcreteProduct | Apresenta aluno e valor do benefício da mensalidade. |
| `VoucherProduto` | ConcreteProduct | Apresenta produto e instruções de retirada na empresa. |
| `EmissorDocumentoResgate` | Creator | Gera o código comum, valida o contexto e chama o método fábrica. |
| Três emissores concretos | ConcreteCreator | Criam o documento correspondente à sua categoria. |
| `SeletorEmissorDocumento` | Seleção | Mantém um mapa de categoria para emissor, montado com os beans injetados pelo Spring. |
| `ResgateVantagemService` | Client | Solicita a emissão, persiste o snapshot e mantém débito e transação. |
| `NotificacaoService` | Consumidor | Agenda os e-mails usando o conteúdo do documento já criado. |

## 5. Estrutura implementada

### 5.1 Contratos principais

```java
public interface DocumentoResgate {
    String codigo();
    Long resgateId();
    TipoDocumentoResgate tipo();
    Date emissao();
    Date validade();
    String titulo();
    String conteudo();
}

public abstract class EmissorDocumentoResgate {
    public DocumentoResgate emitir(ContextoDocumentoResgate contexto) {
        validar(contexto);
        String codigo = gerarCodigo();
        return criarDocumento(contexto, codigo);
    }

    public abstract CategoriaVantagem categoria();

    protected abstract DocumentoResgate criarDocumento(
            ContextoDocumentoResgate contexto, String codigo);
}
```

O método `emitir` contém somente passos comuns. O método `criarDocumento` é o Factory Method implementado por cada emissor concreto.

### 5.2 Seleção sem condicionais extensas

```java
@Component
public class SeletorEmissorDocumento {
    private final Map<CategoriaVantagem, EmissorDocumentoResgate> emissores;

    public SeletorEmissorDocumento(List<EmissorDocumentoResgate> implementacoes) {
        emissores = implementacoes.stream().collect(Collectors.toMap(
                EmissorDocumentoResgate::categoria, emissor -> emissor));
    }

    public EmissorDocumentoResgate selecionar(CategoriaVantagem categoria) {
        EmissorDocumentoResgate emissor = emissores.get(categoria);
        if (emissor == null) throw new IllegalArgumentException("Categoria sem emissor: " + categoria);
        return emissor;
    }
}
```

Uma nova categoria exigirá um novo produto e um novo emissor. O seletor e o serviço de resgate não precisarão ser alterados.

## 6. Dados de cada documento

| Documento | Dados comuns | Dados específicos |
| --- | --- | --- |
| Cupom de restaurante | código, resgate, emissão, validade, aluno, empresa | percentual ou valor do desconto e instruções de uso no estabelecimento |
| Comprovante de mensalidade | código, resgate, emissão, validade, aluno, empresa | identificação do aluno e valor do benefício |
| Voucher de produto | código, resgate, emissão, validade, aluno, empresa | identificação do produto e instruções de retirada |

A implementação consome o `ResultadoBeneficio` calculado pela Strategy da funcionalidade 2.2 e preservado em `AplicacaoBeneficio` pela funcionalidade 2.3. A descrição aplicada desse snapshot alimenta o documento sem recalcular o desconto. Como o ciclo atual ainda não oferece prazo configurável, a validade documental é de 30 dias a partir da emissão.

## 7. Persistência e compatibilidade

`Vantagem` possui o campo obrigatório `categoria`. Para preservar vantagens já cadastradas durante a atualização do banco, o getter e o script de dados tratam registros antigos sem categoria como `PRODUTO`.

`ResgateVantagem` continua usando os campos existentes `codigoCupom` e `dataHora` e possui os dados necessários para preservar o documento emitido:

| Campo | Finalidade |
| --- | --- |
| `codigoCupom` | Mantém o código atual e recebe restrição única no banco. |
| `tipoDocumento` | Registra qual produto concreto foi gerado. |
| `dataValidadeDocumento` | Permite informar e validar o prazo de utilização. |
| `conteudoDocumento` | Snapshot do texto disponibilizado no momento do resgate, persistido como `@Lob`. |
| `tituloDocumento` | Título original apresentado na tela, no extrato e no e-mail. |

O snapshot evita que mudanças posteriores no nome da vantagem, empresa ou instruções alterem documentos antigos. Não foi criada nova tabela ou hierarquia JPA para os três produtos; o snapshot fica associado ao resgate existente.

Dentro da mesma transação, o serviço salva o resgate preliminar para obter seu identificador antes de chamar o emissor. Depois da emissão, atualiza o mesmo registro com o snapshot. Se qualquer etapa falhar, o rollback remove o registro preliminar e desfaz o débito e as mensagens de e-mail. A sequência numérica do banco pode manter uma lacuna, o que não afeta o negócio.

## 8. Diagrama de classes

```mermaid
classDiagram
    class DocumentoResgate {
        <<interface>>
        +codigo() String
        +resgateId() Long
        +tipo() TipoDocumentoResgate
        +emissao() Date
        +validade() Date
        +titulo() String
        +conteudo() String
    }
    class CupomRestaurante
    class ComprovanteMensalidade
    class VoucherProduto
    class EmissorDocumentoResgate {
        <<abstract>>
        +emitir(ContextoDocumentoResgate) DocumentoResgate
        +categoria() CategoriaVantagem
        #criarDocumento(ContextoDocumentoResgate, String) DocumentoResgate
    }
    class EmissorCupomRestaurante
    class EmissorComprovanteMensalidade
    class EmissorVoucherProduto
    class SeletorEmissorDocumento {
        -Map emissores
        +selecionar(CategoriaVantagem) EmissorDocumentoResgate
    }
    class ContextoDocumentoResgate
    class Vantagem {
        +CategoriaVantagem categoria
    }
    class ResgateVantagem {
        +String codigoCupom
        +TipoDocumentoResgate tipoDocumento
        +Date dataValidadeDocumento
        +String tituloDocumento
        +String conteudoDocumento
    }
    class ResgateVantagemService
    class NotificacaoService

    DocumentoResgate <|.. CupomRestaurante
    DocumentoResgate <|.. ComprovanteMensalidade
    DocumentoResgate <|.. VoucherProduto
    EmissorDocumentoResgate <|-- EmissorCupomRestaurante
    EmissorDocumentoResgate <|-- EmissorComprovanteMensalidade
    EmissorDocumentoResgate <|-- EmissorVoucherProduto
    EmissorCupomRestaurante ..> CupomRestaurante : cria
    EmissorComprovanteMensalidade ..> ComprovanteMensalidade : cria
    EmissorVoucherProduto ..> VoucherProduto : cria
    SeletorEmissorDocumento o--> EmissorDocumentoResgate
    ResgateVantagemService --> SeletorEmissorDocumento
    ResgateVantagemService --> ContextoDocumentoResgate
    ResgateVantagemService --> ResgateVantagem
    ResgateVantagem --> Vantagem
    ResgateVantagemService --> NotificacaoService
```

## 9. Diagrama de estados do documento

O diagrama representa o ciclo de emissão do `DocumentoResgate`. Ele não substitui os estados do resgate definidos na funcionalidade 2.3.

```mermaid
stateDiagram-v2
    [*] --> SOLICITADO: resgate aprovado
    SOLICITADO --> GERANDO: categoria identificada
    GERANDO --> GERADO: emissor cria documento válido
    GERANDO --> FALHA_NA_GERACAO: categoria ou dados inválidos
    GERADO --> DISPONIBILIZADO: snapshot persistido e emails agendados
    FALHA_NA_GERACAO --> [*]: transação revertida
    DISPONIBILIZADO --> [*]
```

Se a geração falhar, a transação de resgate será revertida. A falha posterior do provedor de e-mail não invalida o documento: a mensagem permanece na fila persistente para nova tentativa.

## 10. Diagrama de atividades

```mermaid
flowchart TD
    subgraph Aluno
        A[Confirma o resgate]
        O[Visualiza o documento]
    end

    subgraph ResgateVantagemService
        B[Valida aluno, vantagem e saldo]
        C[Debita moedas]
        C2[Salva resgate preliminar e obtém o ID]
        D[Obtém a categoria da vantagem]
        E[Solicita emissor ao seletor]
        J[Persiste resgate e snapshot]
        K[Solicita agendamento dos emails]
    end

    subgraph FactoryMethod
        F[Emissor gera código comum]
        G[Factory Method cria documento concreto]
        H{Documento válido?}
    end

    subgraph NotificacaoService
        L[Cria mensagens com o documento]
        M[Persiste mensagens na fila]
    end

    A --> B --> C --> C2 --> D --> E --> F --> G --> H
    H -- não --> N[Reverte a transação e informa erro]
    H -- sim --> J --> K --> L --> M --> O
```

## 11. Diagrama de implantação

```mermaid
flowchart LR
    subgraph Cliente[Dispositivo do usuário]
        Browser[Navegador - HTML, CSS e JavaScript]
    end

    subgraph Servidor[Servidor da aplicação]
        Spring[Spring Boot - MVC e Factory Method]
        Arquivos[Diretório de imagens das vantagens]
    end

    subgraph Dados[Servidor de banco de dados]
        MySQL[(MySQL - resgates, documentos e fila de emails)]
    end

    subgraph Email[Serviço de email]
        Provedor[Resend API ou servidor SMTP]
    end

    Browser -->|HTTPS / JSON| Spring
    Spring -->|JPA / JDBC| MySQL
    Spring -->|leitura de imagens| Arquivos
    Spring -->|HTTPS ou SMTP| Provedor
```

A geração dos documentos ocorre dentro da aplicação Spring Boot e não exige serviço externo adicional. Resend ou SMTP apenas entrega o conteúdo já gerado. Este recorte pode ser incorporado ao Diagrama de Implantação geral do grupo solicitado no Lab05S02.

## 12. Integração com a arquitetura existente

| Camada | Arquivo ou componente | Mudança implementada |
| --- | --- | --- |
| `model` | `CategoriaVantagem` | Novo enum das três categorias exigidas. |
| `model` | [`Vantagem`](<../demo (2)/demo/src/main/java/moedaEstudantil/model/Vantagem.java>) | Campo `categoria`. |
| `model` | `TipoDocumentoResgate` | Novo enum dos produtos concretos. |
| `model` | [`ResgateVantagem`](<../demo (2)/demo/src/main/java/moedaEstudantil/model/ResgateVantagem.java>) | Código único, tipo, validade e snapshot do documento. |
| `service.documento` | produtos, contexto, criadores e seletor | Implementação isolada do Factory Method. |
| `service` | [`VantagemService`](<../demo (2)/demo/src/main/java/moedaEstudantil/service/VantagemService.java>) | Validar e persistir a categoria escolhida pela empresa. |
| `service` | [`ResgateVantagemService`](<../demo (2)/demo/src/main/java/moedaEstudantil/service/ResgateVantagemService.java>) | Substituir a geração fixa pelo emissor selecionado e persistir o snapshot. |
| `service` | [`NotificacaoService`](<../demo (2)/demo/src/main/java/moedaEstudantil/service/NotificacaoService.java>) | Receber `DocumentoResgate` em vez de apenas o código. |
| `email` | [`NotificacaoTemplates`](<../demo (2)/demo/src/main/java/moedaEstudantil/email/NotificacaoTemplates.java>) | Usar título e conteúdo produzidos pelo documento. |
| `dto` | `VantagemDTO` e `ResgateResultadoDTO` | Expor categoria e documento emitido. |
| `controller` | `VantagemController` | Receber a categoria no cadastro e na edição. |
| frontend empresa | `vantagens.html` e JavaScript relacionado | Adicionar seleção obrigatória da categoria. |
| frontend aluno | `resgatar-vantagens.html` e JavaScript relacionado | Exibir o tipo, a validade e o conteúdo do documento. |

O endpoint de resgate permanece `POST /api/alunos/{alunoId}/resgates/{vantagemId}`. A escolha do documento é uma regra interna e não é enviada pelo aluno, impedindo que o cliente escolha um tipo incompatível com a vantagem.

## 13. Implementação realizada

### Etapa 1 - Modelo e compatibilidade

1. Foram criados os enums de categoria e tipo de documento.
2. A categoria, a unicidade do código e os campos de snapshot foram adicionados.
3. DTOs, cadastro e edição de vantagens foram atualizados.
4. Vantagens antigas são tratadas como `PRODUTO` durante a transição.

### Etapa 2 - Factory Method

1. `DocumentoResgate` e `ContextoDocumentoResgate` foram criados.
2. Os três produtos concretos foram implementados.
3. O emissor abstrato e os três emissores concretos foram implementados.
4. O seletor usa os beans injetados pelo Spring.
5. Cada emissor possui testes isolados.

### Etapa 3 - Fluxo de resgate e notificações

1. O seletor foi integrado ao `ResgateVantagemService`.
2. O resgate preliminar é salvo para obter o ID e, na mesma transação, recebe código, tipo, validade, título e conteúdo.
3. O documento completo é passado ao `NotificacaoService`.
4. A fila, as retentativas e os provedores de e-mail existentes foram preservados.

### Etapa 4 - Interface

1. A categoria foi adicionada ao formulário da empresa.
2. O documento concreto é exibido após o resgate do aluno.
3. Documento e validade são exibidos no extrato a partir do snapshot.

### Etapa 5 - Validação

1. Foram adicionados testes unitários dos emissores, resgate, notificações e contratos do frontend.
2. A persistência do snapshot é verificada pelo fluxo de serviço e pelo contexto JPA da aplicação.
3. A interface e os e-mails usam o mesmo documento emitido.
4. Os diagramas deste documento refletem as classes implementadas.

## 14. Estratégia de testes

| Nível | Cenário principal |
| --- | --- |
| Unitário | Cada emissor cria o produto correto com os dados específicos obrigatórios. |
| Unitário | Categoria sem emissor e contexto incompleto são rejeitados. |
| Unitário | Código é único, possui formato válido e validade posterior à emissão. |
| Serviço | O resgate persiste o mesmo código devolvido ao aluno e enviado à empresa. |
| Serviço | Falha na geração reverte débito, transação e mensagens de e-mail. |
| Integração | Alterar a vantagem depois do resgate não modifica o snapshot antigo. |
| Integração | Falha no provedor mantém a mensagem na fila sem apagar o documento. |
| Frontend | Empresa seleciona categoria e aluno visualiza tipo, conteúdo e validade. |

## 15. Critérios de aceitação

1. Cada categoria produz o documento concreto correspondente.
2. Cada documento persistido possui um código único.
3. O serviço de resgate não contém `if` ou `switch` para montar documentos.
4. Aluno e empresa recebem o mesmo código e as informações específicas da categoria.
5. O documento permanece consultável com os dados originais após mudanças na vantagem.
6. Falha de geração não debita moedas nem cria resgate parcial.
7. Falha de envio de e-mail mantém a mensagem para retentativa.
8. O fluxo permanece integrado à arquitetura MVC e ao endpoint de resgate existente.

## 16. Decisões de escopo

- O documento é texto estruturado exibido na tela e enviado por e-mail; geração de PDF não é exigida pelo enunciado.
- Não foi criado microserviço de documentos.
- Não foi criada tabela por tipo de documento.
- A funcionalidade 2.4 não calcula benefícios e não controla transições do resgate; ela consome os resultados das funcionalidades 2.2 e 2.3.
- A validade é de 30 dias a partir da emissão enquanto não existir um ciclo configurável na funcionalidade 2.3.

## 17. Referências

- Enunciado da Release 3, seção 2.4 e processo de desenvolvimento Lab05S01-Lab05S03.
- Gamma, E. et al. *Design Patterns: Elements of Reusable Object-Oriented Software*. Addison-Wesley, 1994.
- Refactoring.Guru. [Factory Method](https://refactoring.guru/pt-br/design-patterns/factory-method).
