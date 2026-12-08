# Roteiro completo da apresentação — Lab 05

## Divisão da equipe

| Integrante | Slides | Parte da apresentação |
|---|---:|---|
| Pedro | 1 a 4 | Introdução, problema, solução e Strategy |
| Luiz | 5 a 8 | State, Factory Method, fluxo e MVC |
| Caio | 9 a 12 | Evolução, implantação, validação e conclusão |

> As falas foram escritas em linguagem simples. Não é necessário decorar exatamente. O ideal é entender a ideia de cada slide e falar naturalmente.

---

# Pedro — slides 1 a 4

## Slide 1 — Sistema de Moeda Estudantil

**Tempo aproximado: 30 segundos**

> Boa noite. Nós somos Pedro, Luiz e Caio, e vamos apresentar a evolução do nosso Sistema de Moeda Estudantil.
>
> Nesta etapa do trabalho, nós melhoramos principalmente o processo de resgate de vantagens. Para organizar melhor o código, utilizamos três padrões de projeto: Strategy, State e Factory Method.
>
> Durante a apresentação, vamos mostrar o problema que existia, como esses padrões foram aplicados e como eles funcionam juntos no sistema.

## Slide 2 — O desafio

**Tempo aproximado: 40 segundos**

> Antes de escolher os padrões, nós analisamos o fluxo de resgate e encontramos três partes que poderiam mudar com frequência.
>
> A primeira era o cálculo do benefício, porque uma vantagem pode ter desconto fixo, percentual, progressivo ou baseado na pontuação do aluno.
>
> A segunda era o estado do resgate, que pode ser solicitado, confirmado, cancelado ou expirado.
>
> A terceira era o documento entregue ao aluno, porque cada categoria precisa de um documento diferente.
>
> Se todas essas regras ficassem juntas no mesmo código, o sistema seria mais difícil de alterar e testar.

## Slide 3 — A decisão

**Tempo aproximado: 35 segundos**

> Para resolver esses três problemas, nós escolhemos um padrão para cada responsabilidade.
>
> O Strategy ficou responsável por escolher a regra usada no cálculo do benefício.
>
> O State ficou responsável por controlar as mudanças de estado do resgate.
>
> E o Factory Method ficou responsável por criar o documento correto para cada categoria de vantagem.
>
> Dessa forma, cada padrão resolve uma parte específica, sem deixar o serviço principal cheio de verificações e condições.

## Slide 4 — Strategy

**Tempo aproximado: 45 segundos**

> O primeiro padrão é o Strategy. Ele permite que o sistema use diferentes formas de calcular o benefício sem precisar alterar o fluxo principal do resgate.
>
> No nosso sistema existem quatro estratégias: benefício fixo, percentual, progressivo e por pontuação.
>
> A classe `CalculadoraBeneficio` recebe os dados e escolhe a estratégia configurada na vantagem. Depois disso, a estratégia realiza o cálculo e devolve o custo final.
>
> O resultado também fica salvo no resgate. Isso é importante porque, mesmo que a empresa altere a vantagem depois, o histórico continua mostrando o desconto que realmente foi aplicado naquele momento.

### Passagem para o Luiz

> Agora o Luiz vai explicar como controlamos o ciclo de vida do resgate e como os documentos são criados.

---

# Luiz — slides 5 a 8

## Slide 5 — State

**Tempo aproximado: 45 segundos**

> O padrão State foi usado para controlar o ciclo de vida do resgate.
>
> Quando o resgate é criado, ele começa como solicitado. Depois que o documento é emitido, ele passa para aguardando utilização.
>
> A partir desse estado, a empresa pode confirmar o resgate, o aluno pode cancelar, ou o sistema pode considerar o documento expirado.
>
> Depois de confirmado, cancelado ou expirado, o resgate chega a um estado final e não pode mais ser alterado.
>
> Assim, o próprio padrão impede ações inválidas, como confirmar um resgate que já foi cancelado.

## Slide 6 — Factory Method

**Tempo aproximado: 45 segundos**

> O Factory Method foi utilizado para criar documentos diferentes de acordo com a categoria da vantagem.
>
> Se a vantagem for de restaurante, o sistema cria um cupom de restaurante. Se for relacionada à mensalidade, ele cria um comprovante. Para um produto, ele cria um voucher de retirada.
>
> Todos esses documentos seguem a mesma estrutura básica, mas cada um possui seu próprio conteúdo e suas próprias instruções.
>
> Com isso, podemos adicionar um novo tipo de documento no futuro sem modificar todo o processo de resgate.

## Slide 7 — Fluxo integrado

**Tempo aproximado: 45 segundos**

> Neste slide podemos ver os três padrões funcionando juntos.
>
> Primeiro, o aluno solicita o resgate de uma vantagem. O Strategy calcula o benefício e define o valor que será pago.
>
> Depois, o sistema verifica e debita o saldo do aluno. Em seguida, o Factory Method cria o documento correto.
>
> Por último, o State altera o resgate para aguardando utilização, permitindo que ele seja confirmado ou cancelado.
>
> Todo esse processo acontece dentro da mesma transação. Se alguma etapa falhar, as alterações são desfeitas e o saldo do aluno não fica incorreto.

## Slide 8 — Integração com MVC

**Tempo aproximado: 40 segundos**

> Os padrões foram adicionados sem quebrar a organização MVC que o sistema já utilizava.
>
> Os Controllers recebem as ações do navegador, como solicitar, confirmar ou cancelar um resgate.
>
> Os Services coordenam as regras do sistema e chamam os padrões quando necessário.
>
> Os Repositories fazem o acesso ao banco de dados, enquanto as classes de Model representam os dados do sistema.
>
> Essa separação deixa cada camada com uma responsabilidade clara e facilita a manutenção do projeto.

### Passagem para o Caio

> Agora o Caio vai mostrar como o modelo evoluiu, como o sistema é implantado e como nós validamos o trabalho.

---

# Caio — slides 9 a 12

## Slide 9 — Evolução do modelo

**Tempo aproximado: 40 segundos**

> Comparando com a versão anterior, o resgate era bem mais simples e possuía regras fixas.
>
> Ele não controlava corretamente o ciclo de vida e também utilizava um código de cupom genérico para qualquer vantagem.
>
> Na versão atual, temos contratos separados para as políticas, para os estados e para os documentos.
>
> Também salvamos os dados do benefício e do documento no momento do resgate. Com isso, o modelo ficou mais próximo do código que realmente está sendo executado.

## Slide 10 — Implantação

**Tempo aproximado: 45 segundos**

> Na implantação, o usuário acessa o sistema pelo navegador utilizando HTML, CSS e JavaScript.
>
> O navegador se comunica com a aplicação Spring Boot, que contém os Controllers, Services e as regras de negócio. O sistema foi desenvolvido em Java.
>
> Para armazenar os dados, usamos o banco MySQL. Os e-mails podem ser enviados por SMTP ou pelo serviço Resend.
>
> O sistema também possui uma integração opcional com o Ollama para recursos de inteligência artificial. Caso ele não esteja disponível, o sistema continua funcionando com uma alternativa local.

## Slide 11 — Validação

**Tempo aproximado: 40 segundos**

> Para verificar se a implementação estava funcionando, executamos testes no backend e no frontend.
>
> Foram executados 165 testes Java e 95 testes JavaScript. Também verificamos a compilação dos 10 diagramas Mermaid usados na documentação.
>
> Na demonstração, o fluxo principal começa com a empresa configurando uma vantagem. Depois, o aluno realiza o resgate e recebe o documento. Por fim, a empresa pode confirmar a utilização ou o aluno pode cancelar quando a regra permitir.

## Slide 12 — Conclusão

**Tempo aproximado: 35 segundos**

> Como resultado, os três padrões melhoraram pontos diferentes do sistema.
>
> O Strategy tornou as regras de benefício mais fáceis de ampliar. O State trouxe segurança para as mudanças de estado. E o Factory Method organizou a criação dos documentos.
>
> Com isso, o processo de resgate ficou mais extensível, seguro e rastreável, além de continuar integrado com a arquitetura MVC.
>
> Essa foi a nossa apresentação. Obrigado pela atenção e agora estamos disponíveis para perguntas.

---

# Resumo rápido para lembrar durante a apresentação

## Pedro

1. Apresentar o sistema e os três padrões.
2. Explicar os três problemas encontrados.
3. Relacionar cada problema com um padrão.
4. Explicar as quatro estratégias de benefício.

## Luiz

1. Explicar os estados e as transições do resgate.
2. Mostrar os três tipos de documento.
3. Percorrer o fluxo completo do resgate.
4. Mostrar como os padrões entram no MVC.

## Caio

1. Comparar a versão antiga com a atual.
2. Explicar navegador, Spring Boot, MySQL, e-mail e Ollama.
3. Apresentar os testes e o roteiro da demonstração.
4. Relembrar os benefícios dos três padrões e encerrar.

# Dicas para o grupo

- Falem olhando para a turma, usando o slide apenas como apoio.
- Não tentem decorar todas as palavras. Decorem a ideia principal de cada slide.
- Evitem correr. Uma pequena pausa entre os assuntos deixa a explicação mais clara.
- Pedro passa a fala para Luiz depois do slide 4.
- Luiz passa a fala para Caio depois do slide 8.
- Se alguém esquecer uma parte, o próximo integrante pode continuar normalmente sem voltar o slide.
