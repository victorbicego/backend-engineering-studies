# 1.2 Sealed classes e interfaces — roteiro de podcast

Versão em áudio da aula [1.2 Sealed classes e interfaces](02-sealed-classes-e-interfaces.md), para ouvir em vez de ler. Duração estimada: 15 a 17 minutos.

**Como gerar o áudio:** abra o [Google AI Studio](https://aistudio.google.com/generate-speech), escolha o modelo Gemini Flash TTS mais recente, a voz Charon e o idioma português (Brasil). Cole uma parte por vez no campo de texto e gere; depois junte os quatro áudios na ordem. As marcações entre colchetes, como `[medium pause]` ou `[curious]`, são direção de atuação: o modelo interpreta e não lê em voz alta. Cada parte tem menos de 4.000 bytes, o limite de uma geração.

## Parte 1 — Abertura e o problema do "ou"

```text
[positive] Olá, bem-vindo de volta. [medium pause] Na aula passada, o record. Um tipo que é os seus dados, e que modela um "e": um período tem início e fim. [medium pause] Hoje a gente vai modelar o "ou".

[curious] Pensa num sistema de cobrança, e no status de uma cobrança. Ela pode estar aberta, ou em negociação, ou paga, ou cancelada. Quatro opções. [medium pause] Como isso costuma ser modelado hoje?

[calm] Quase sempre assim: uma classe Cobranca, com um enum de status. E aí começam a aparecer campos que só fazem sentido em alguns estados. Uma data de vencimento, que só vale se a cobrança está aberta. O número de parcelas, só se está em negociação. A data de pagamento, só se está paga. E o motivo do cancelamento, só se está cancelada.

[seriousness] E agora a pergunta que dói. [slow] O que impede uma cobrança com status pago e data de pagamento nula? [medium pause] Nada. O tipo deixa. Então o código se enche de ifs: se o status é pago e a data é nula, lança erro. Espalhados por todo canto.

[medium pause] E tem um segundo problema. Se você tentar resolver com herança, uma interface e uma classe por estado, a hierarquia fica aberta. Qualquer um, em qualquer lugar, pode criar um quinto estado. Então o compilador nunca sabe se você tratou todos os casos. Você coloca um default no final, e torce.

[slow] O que a gente quer é dizer ao compilador: estas são todas as variações que existem, e nenhuma outra vai aparecer. [medium pause] É exatamente isso que uma sealed class faz.
```

## Parte 2 — Como funciona

```text
[positive] Sealed quer dizer selada. É recurso definitivo desde o Java dezessete. Você escreve: sealed interface StatusCobranca, depois a palavra permits, e a lista: Aberta, EmNegociacao, Paga e Cancelada. [medium pause] Pronto. Só esses quatro tipos podem implementar essa interface. Qualquer outro dá erro de compilação.

[calm] Cada tipo da lista precisa dizer, explicitamente, como a hierarquia continua a partir dele. São três opções. [slow] Final: ninguém mais estende. Sealed: só estende quem ele permitir. E non-sealed: a herança volta a ser aberta dali para baixo, como um ponto de extensão consciente.

[excited] E aqui a aula passada se encaixa perfeitamente. Record já é final por natureza. Então cada estado vira um record que implementa a interface selada, e carrega exatamente os seus dados. [medium pause] Aberta tem o vencimento. EmNegociacao tem o número de parcelas e o próximo vencimento. Paga tem a data do pagamento e o valor pago. Cancelada tem o motivo.

[slow] E repara no que aconteceu. Não existe mais cobrança paga sem data de pagamento. O único jeito de criar um Paga exige a data. E o construtor compacto pode exigir que ela não seja nula. [medium pause] Estados inválidos não podem ser representados. Aqueles ifs espalhados simplesmente desaparecem, porque o próprio tipo torna o erro impossível.

[medium pause] Agora, onde esses tipos podem morar. [calm] Se estão todos no mesmo arquivo, você pode até omitir o permits, e o compilador descobre a lista. Num projeto sem módulos Java, que é o caso da maioria das aplicações Spring, eles precisam estar no mesmo pacote. E num projeto com módulos, no mesmo módulo.

[medium pause] Uma última curiosidade: um enum também pode implementar uma interface selada. Dá para misturar valores fixos e records na mesma hierarquia, quando fizer sentido.
```

## Parte 3 — Exaustividade, sealed ou enum, e vantagens

```text
[positive] Agora o motivo pelo qual tudo isso importa. [medium pause] Uma palavra: exaustividade.

[slow] Numa hierarquia aberta, o compilador nunca conhece todos os casos, então não tem como verificar se um switch tratou todos. Numa hierarquia selada, ele conhece. [medium pause] E isso muda tudo no dia em que alguém adiciona um quinto estado. Digamos, prescrita. [excited] Todo switch que não trata o caso novo para de compilar. E aponta exatamente a linha onde você precisa mexer. O bug que ia aparecer em produção aparece na sua IDE.

[medium pause] Como escrever esse switch, desmontando cada record, é o assunto da próxima aula. Hoje basta entender por que o compilador consegue fazer essa checagem: porque a lista é fechada.

[curious] E aí vem a pergunta natural: mas o enum também não tem exaustividade no switch? Quando usar um, quando usar o outro?

[calm] O enum tem instâncias fixas e únicas, e todos os valores carregam os mesmos campos. Sealed com records permite quantas instâncias você quiser, cada caso com dados diferentes. [medium pause] Então a regra prática é esta. [slow] Se os casos diferem só no nome, use enum. Moeda, canal, idioma. Se diferem nos dados que carregam, use sealed.

[medium pause] Resumindo as vantagens. Estados inválidos impossíveis. Mudanças guiadas pelo compilador. E documentação viva: a declaração mostra todas as variações num lugar só.

[positive] E um uso que pouca gente pensa: resultado de operação. Um ResultadoPagamento selado, com três casos: aprovado, saldo insuficiente e conta bloqueada. [medium pause] Quem chama é obrigado a tratar cada resultado. Uma exceção, ao contrário, pode ser simplesmente ignorada.
```

## Parte 4 — Limites, detalhes e recapitulação

```text
[seriousness] Agora os limites. Quatro pontos.

[slow] Primeiro: adicionar um caso quebra quem usa o tipo. De propósito. Dentro do seu serviço, é exatamente o que você quer. Mas numa biblioteca usada por outros times, é uma mudança incompatível. Pense duas vezes antes de expor um tipo selado assim.

[medium pause] Segundo: o JSON e o banco não entendem hierarquias. No JSON, você usa a anotação JsonTypeInfo, com um campo discriminador, tipo "tipo igual a PAGA", e lista os subtipos com JsonSubTypes. Liste explicitamente, sem depender de detecção automática. [medium pause] No banco, o mais simples é uma coluna com o nome do status e colunas opcionais para os dados de cada caso, convertidas num lugar só, por exemplo no repositório. Mapear isso como herança de entidades JPA raramente vale a pena.

[medium pause] Terceiro: os subtipos ficam presos ao mesmo pacote. Na prática isso costuma ser bom, porque os casos ficam juntos.

[medium pause] Quarto: se outros times ou plugins precisam criar variações, sealed não serve. Aí a hierarquia precisa ser aberta.

[calm] E três detalhes finais. [medium pause] Um: uma hierarquia pode ter níveis. Encerrada pode ser outra interface selada, agrupando paga e cancelada. Assim um switch trata as duas de uma vez, ou cada uma separada. [medium pause] Dois: o método getPermittedSubclasses devolve a lista de subtipos. Útil num teste que garante que todo status tem um template de mensagem. [medium pause] E três, [seriousness] esse é importante: sealed controla quem pode criar subtipos, e não quem pode criar instâncias. Qualquer código pode dar new Paga. Se só o domínio pode mudar o status, as transições ficam em métodos do agregado.

[long pause] Recapitulando, em três pontos.

[slow] Um: sealed fecha a hierarquia. Só quem está no permits entra, e cada subtipo escolhe entre final, sealed e non-sealed.

[medium pause] Dois: sealed com records torna estados inválidos impossíveis, e permite ao compilador checar exaustividade.

[medium pause] Três: se os casos diferem só no nome, enum. Se diferem nos dados, sealed.

[calm] Se você quiser praticar: procure, num código que você conhece, um enum de status com campos que só valem em certos estados. Remodele com uma sealed interface e records. [medium pause] E faça uma lista de quais validações e quais ifs de campo nulo desapareceram.

[curious] Na próxima aula: pattern matching. Como escrever aquele switch que reconhece cada estado, desmonta o record e usa os dados direto. [medium pause] Até lá!
```

---

[← Aula 1.2 Sealed classes e interfaces](02-sealed-classes-e-interfaces.md) · [← Índice](README.md)
