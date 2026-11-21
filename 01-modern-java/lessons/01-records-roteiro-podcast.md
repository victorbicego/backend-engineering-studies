# 1.1 Records — roteiro de podcast

Versão em áudio da aula [1.1 Records](01-records.md), para ouvir em vez de ler. Duração estimada: 15 a 17 minutos.

**Como gerar o áudio:** cole cada parte no ElevenLabs (modelo Eleven v3 ou v4) com uma voz em português do Brasil. As marcações entre colchetes, como `[pause]` ou `[curious]`, são direção de atuação: o modelo interpreta e não lê em voz alta. Cada parte cabe numa geração; gere as quatro e junte na ordem. Em outras ferramentas de voz, apague as marcações antes de colar.

## Parte 1 — Abertura e a ideia central

```text
[warm] Olá, e bem-vindo ao primeiro episódio do módulo de Java moderno. [pause] Hoje o assunto é records. E eu quero que você saia daqui entendendo uma ideia só, que vai aparecer de novo em todo o módulo.

[curious] Mas primeiro, um exercício de memória. Lembra da última classe que você escreveu só para carregar dados? Um DTO, um evento, um valor de dinheiro... [pause] Quantas linhas ela tinha?

[thoughtful] Vamos imaginar uma classe Periodo, com duas datas: o início e o fim. Para ficar bem feita, ela precisa de dois campos privados e finais. Um construtor. Dois getters. Um equals, um hashCode e um toString. [pause] Umas quarenta linhas, para dizer uma coisa simples: um período é um início e um fim.

[laughs softly] E o pior nem é o tamanho. É que alguém adiciona um campo novo e esquece de atualizar o equals. Tudo compila. E meses depois aparece um bug estranho num HashMap, ou num Set, que ninguém consegue explicar.

[warm] O record resolve isso. Ele virou recurso oficial no Java dezesseis. Mas, atenção, [slows down] a ideia central do record não é economizar linhas. É declarar que aquele tipo é apenas os seus dados.

[pause] Pensa no número cinco. Dois cincos são iguais. Não existe "um cinco diferente do outro cinco", com algum estado escondido lá dentro. [pause] O record funciona igual. Dois períodos com as mesmas datas são o mesmo período. A identidade dele é dada pelos valores. [pause] Guarda essa frase, porque ela explica quase tudo o que vem a seguir.
```

## Parte 2 — O que o compilador gera e o construtor compacto

```text
[warm] Então, como se escreve um record? Você escreve a palavra record, o nome, Periodo, e entre parênteses os componentes: início e fim. Uma linha só.

[pause] E a partir dela o compilador gera seis coisas. Vou contar nos dedos. [slows down] Um: uma classe final, que estende uma classe especial do Java chamada Record. Dois: um campo privado e final para cada componente. Três: o construtor com todos os componentes, que se chama construtor canônico. Quatro: um método de acesso para cada componente. Cinco: equals e hashCode, comparando todos os componentes. E seis: um toString legível.

[serious] Sobre o item quatro, um detalhe que pega muita gente. O método de acesso não se chama getInicio. Ele se chama só... inicio. Sem o "get".

[pause] E um ponto de performance, porque é pergunta comum. Não tem mágica em tempo de execução. Um record roda tão rápido quanto a classe que você escreveria à mão.

[curious] Agora, e a validação? Um período com o fim antes do início não faz sentido. Onde entra esse if?

[excited] Entra no construtor compacto. Dentro do record, você escreve só o nome, Periodo, sem lista de parâmetros, e abre o bloco. Ali você checa: início não pode ser nulo, fim não pode ser nulo, e o fim não pode ser antes do início. [pause] Você não escreve as atribuições. O compilador faz isso sozinho, no final.

[thoughtful] E dá para fazer mais do que validar. Dá para normalizar. Pensa num record Dinheiro, com um valor BigDecimal e uma moeda do tipo Currency. No construtor compacto, você pode reatribuir o parâmetro valor, ajustando para o número de casas decimais da moeda. Duas casas para o euro, arredondando com HALF_EVEN. [pause] Como o compilador atribui os campos só no final, ele usa o valor já ajustado. A única coisa que você não pode escrever ali dentro é "this ponto valor igual". A atribuição é sempre a automática.

[pause] E para criar instâncias, em vez de vários construtores, prefira fábricas estáticas com nome. Periodo ponto doMes. Dinheiro ponto euros. O nome já explica a intenção.

[slows down] O grande ganho de tudo isso: não existe um Periodo inválido em lugar nenhum do sistema. Se o objeto existe, a validação já passou. Quem recebe um Periodo não precisa validar de novo.
```

## Parte 3 — Regras e armadilhas

```text
[warm] Vamos às regras do jogo. O que um record pode e não pode ter.

[pause] Ele pode ter métodos, estáticos ou não. Pode ter constantes estáticas. Pode implementar interfaces, e isso vai ser a base da próxima aula. Pode ser genérico, tipo uma Página de T. E pode ser declarado dentro de um método, o chamado record local, ótimo para guardar um resultado intermediário num stream.

[pause] O que ele não pode: estender outra classe, ser estendido, ou ter qualquer campo de instância além dos componentes. O estado do record é exatamente o que está entre os parênteses.

[serious] Agora, cinco armadilhas. Essas valem ouro em entrevista.

[slows down] Primeira: a imutabilidade é rasa. O campo é final, então a referência não muda. Mas se o componente for uma lista, quem tem a lista original ainda pode alterar o conteúdo. A saída é copiar no construtor compacto com List ponto copyOf. Isso cria uma cópia imutável e, de bônus, rejeita elementos nulos.

[pause] Segunda: arrays. Com array como componente, o equals compara a referência, e não o conteúdo. Prefira uma lista.

[pause] Terceira, e essa é traiçoeira: o BigDecimal. [slows down] Dez vírgula cinco e dez vírgula cinquenta não são iguais para o equals do BigDecimal, porque ele compara também a escala, o número de casas. E o record herda esse comportamento. [pause] É por isso que o Dinheiro normaliza a escala no construtor. Depois disso, valores iguais têm a mesma representação, e o equals faz o que o negócio espera.

[pause] Quarta: o toString mostra tudo. Um record Devedor com nome, e-mail e IBAN vai parar inteiro no log. Em dados pessoais, sobrescreva o toString e mascare os campos.

[pause] Quinta: o record não rejeita nulo sozinho. Se o campo é obrigatório, valide no construtor compacto.

[thoughtful] E uma observação de design: não existe builder nativo. Se o seu record tem doze componentes e está difícil de construir, isso geralmente é sinal de que faltam tipos menores ali dentro.
```

## Parte 4 — Lombok, JPA e recapitulação

```text
[curious] Duas perguntas que todo dev Spring faz. A primeira: record ou Lombok, com a anotação Value?

[thoughtful] Os dois geram classes imutáveis com equals e hashCode. Mas o record é da linguagem. Não precisa de plugin, e não quebra quando você atualiza o JDK, que é o problema mais comum do Lombok. E só o record funciona com pattern matching, que vem daqui a duas aulas. [pause] O Lombok ainda ganha em builder e no With. Então: código novo, valor imutável, use record.

[curious] Segunda pergunta: posso usar record como entidade JPA?

[serious] Não. [pause] E o porquê liga com a ideia do começo da aula. Uma entidade tem identidade própria, o ID. Duas faturas com os mesmos dados e IDs diferentes são faturas diferentes. O record faz o contrário: é igual por valor. [pause] Além disso, o Hibernate precisa de construtor sem argumentos, de campos que ele possa alterar, e de criar proxies que estendem a sua classe. Tudo o que o record proíbe.

[warm] Mas record e persistência se dão bem em três lugares. Como Embeddable, por exemplo um Dinheiro dentro de uma entidade, desde o Hibernate seis ponto dois. Como projeção de consulta. E com o JdbcClient, mapeando linha direto para record.

[long pause] [warm] Recapitulando, em três pontos.

[slows down] Um: record é um tipo que é os seus dados. Igual por valor, como o número cinco. O compilador gera construtor, acessores sem "get", equals, hashCode e toString.

[pause] Dois: o construtor compacto valida e normaliza. Se o objeto existe, ele é válido.

[pause] Três: cuidado com lista, array, escala do BigDecimal e toString com dados pessoais. E entidade JPA continua sendo classe.

[thoughtful] Se você quiser praticar, a sugestão é implementar o record Dinheiro que a gente usou de exemplo. Com validação de nulo e de valor negativo, normalização para duas casas, os métodos somar, subtrair e multiplicar, e uma fábrica chamada euros. [pause] Depois, escreva um teste provando que dez vírgula cinco euros é igual a dez vírgula cinquenta euros. Se esse teste passar, você entendeu a aula.

[curious] Na próxima aula, a pergunta é: o record modela um "e". Um período tem início e fim. [pause] Mas como modelar um "ou"? Uma cobrança que está aberta, ou em negociação, ou paga... [pause] [warm] É aí que entram as sealed classes. Até lá!
```

---

[← Aula 1.1 Records](01-records.md) · [← Índice](README.md)
