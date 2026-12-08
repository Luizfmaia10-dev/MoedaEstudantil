# Roteiro de falas — apresentação Lab 05

As falas foram divididas em blocos para reduzir trocas entre os integrantes. Os nomes podem substituir `Integrante 1`, `Integrante 2` e `Integrante 3` depois.

## Integrante 1 — contexto e Strategy

### Slide 1 — Capa

> Vamos apresentar a evolução do Sistema de Moeda Estudantil. Nesta release aplicamos Strategy, State e Factory Method para melhorar o fluxo de resgate.

### Slide 2 — O desafio

> O resgate possuía três pontos de mudança: calcular o benefício, controlar o estado e emitir documentos diferentes. Concentrar tudo no mesmo fluxo aumentaria o acoplamento.

### Slide 3 — A decisão

> Separamos cada responsabilidade com um padrão específico. Strategy cuida do cálculo, State das transições e Factory Method da criação dos documentos.

### Slide 4 — Strategy

> O Strategy permite trocar a política de benefício sem alterar o serviço de resgate. O resultado aplicado também fica salvo como snapshot, preservando o histórico.

## Integrante 2 — State, Factory Method e integração

### Slide 5 — State

> O State controla quais ações são válidas em cada etapa do resgate. Depois de confirmado, cancelado ou expirado, o resgate não aceita novas transições.

### Slide 6 — Factory Method

> O Factory Method escolhe o documento pela categoria da vantagem. Assim, restaurante gera cupom, mensalidade gera comprovante e produto gera voucher.

### Slide 7 — Fluxo integrado

> No fluxo completo, o Strategy calcula, a conta é debitada, a Factory emite o documento e o State libera a utilização. Tudo acontece na mesma transação.

### Slide 8 — Integração MVC

> Os padrões foram integrados sem quebrar o MVC. Controllers recebem as ações, Services coordenam as regras e Repositories persistem os dados.

## Integrante 3 — evolução, implantação e conclusão

### Slide 9 — Evolução do modelo

> Antes, o resgate tinha regras fixas e não possuía ciclo de vida. Agora temos contratos extensíveis e snapshots que mantêm o modelo alinhado ao código.

### Slide 10 — Implantação

> O navegador acessa a aplicação Spring Boot, que usa Java e MySQL. E-mail e Ollama são serviços externos, sendo a integração com IA opcional.

### Slide 11 — Validação

> Validamos a solução com testes Java, JavaScript e compilação dos diagramas. Na demonstração mostramos o cadastro, o resgate e a confirmação ou cancelamento.

### Slide 12 — Encerramento

> Com os três padrões, o resgate ficou extensível, seguro e rastreável. Isso facilita novas regras sem comprometer o histórico ou o fluxo atual.

## Distribuição resumida

| Integrante | Slides | Tema |
|---|---:|---|
| Integrante 1 | 1–4 | Introdução, problema, padrões e Strategy |
| Integrante 2 | 5–8 | State, Factory Method, fluxo e MVC |
| Integrante 3 | 9–12 | Evolução, implantação, validação e conclusão |
