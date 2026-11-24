# 29.1 Como as entrevistas de código funcionam

Uma rodada típica dura de 45 a 60 minutos, num editor compartilhado (CoderPad, HackerRank, CodeSignal) ou às vezes no próprio IntelliJ com compartilhamento de tela. Você recebe um ou dois problemas, normalmente sem poder rodar o código ou com testes limitados. Algumas empresas trocam isso por um exercício para casa ou por uma tarefa mais próxima do dia a dia ("implemente este endpoint", "encontre o bug"), mas muitas empresas grandes na Alemanha e na Suíça ainda mantêm pelo menos uma rodada no formato clássico (confirme o formato com o recrutador). Os formatos mudam rápido: há rodadas em pair programming, de depuração ou de refatoração, e a política sobre IA varia de empresa para empresa. Pergunte antes da entrevista se pode usar IA e a IDE, e quais versão e linguagem do Java o editor oferece.

O entrevistador avalia quatro coisas, e a solução final é só uma delas:

1. **Entendimento do problema:** fez perguntas, considerou casos de borda?
2. **Raciocínio:** chegou a uma solução de forma estruturada, considerando alternativas e complexidade?
3. **Código:** é correto, legível, com nomes claros?
4. **Comunicação e verificação:** explicou o que estava fazendo, testou o próprio código, encontrou os próprios bugs?

Um método em sete passos, para usar em todos os problemas, inclusive nos de prática:

1. **Entender:** repita o problema com as suas palavras. Pergunte: o array pode ser vazio? Pode ter números negativos ou repetidos? O tamanho máximo da entrada? (o tamanho indica a complexidade esperada, aula 29.2). Já vem ordenado?
2. **Exemplos:** escreva dois ou três exemplos pequenos, incluindo um caso de borda.
3. **Força bruta:** descreva a solução mais simples que funciona e a sua complexidade, mesmo que seja ruim. Isso mostra que você entendeu e dá um ponto de partida.
4. **Otimizar:** procure o gargalo da força bruta e um padrão que o elimine (as aulas seguintes são esses padrões). Diga a complexidade da nova ideia **antes** de codificar, e confirme com o entrevistador.
5. **Codificar:** com nomes claros, métodos auxiliares quando ajudam, sem pressa excessiva.
6. **Testar:** percorra o código à mão com um exemplo, linha por linha, e depois com os casos de borda.
7. **Complexidade final:** de tempo e de espaço, e o que mudaria se a entrada fosse muito maior.

Exemplo completo do método, com o problema "dados um array e um alvo, encontre os índices de dois números que somam o alvo":

```text
1. Entender: existe sempre exatamente uma resposta? Posso usar o mesmo elemento duas vezes? (não)
2. Exemplo: [2, 7, 11, 15], alvo 9 -> [0, 1]. Borda: [3, 3], alvo 6 -> [0, 1].
3. Força bruta: testar todos os pares: O(n²) de tempo, O(1) de espaço.
4. Otimizar: para cada número x, preciso saber rapidamente se (alvo - x) já apareceu.
   "Saber rapidamente se já vi" -> HashMap de valor para índice: O(n) de tempo, O(n) de espaço.
5-7. Código abaixo; testar com [3, 3]: ao ler o segundo 3, o primeiro já está no mapa -> [0, 1].
```

```java
int[] doisSomandoAlvo(int[] nums, int alvo) {
    Map<Integer, Integer> vistos = new HashMap<>();      // valor -> índice
    for (int i = 0; i < nums.length; i++) {
        Integer j = vistos.get(alvo - nums[i]);           // o complemento já apareceu?
        if (j != null) return new int[]{j, i};
        vistos.put(nums[i], i);                           // só depois de verificar: não usa o mesmo elemento
    }
    return new int[0];
}
```

Fale em voz alta durante todo o processo. Silêncio de cinco minutos é o pior cenário: o entrevistador não consegue ajudar nem avaliar o seu raciocínio. Se travar, diga o que está pensando ("estou tentando evitar o segundo laço; o que eu preciso saber em cada passo é...").

**Por que algoritmos, se no dia a dia eu uso Spring e banco?** Porque é um jeito padronizado (e imperfeito) de as empresas avaliarem raciocínio, código e comunicação em 45 minutos, com o mesmo problema para todos os candidatos. Os padrões também aparecem no trabalho mais do que parece: um `contains` numa lista dentro de um laço, um cache LRU, uma fila de prioridade de tarefas, um grafo de dependências. Os problemas deste tópico têm solução de referência no módulo `29-algorithms` apenas para dois casos (`TwoSum` e `LruCache`); o restante dos trechos está nas aulas, e você os transforma em classes com testes conforme pratica. Para nível sênior e staff, o peso costuma ser menor que o do system design, mas um resultado ruim aqui ainda pode eliminar.

**E se eu não resolver por completo?** Muitas vezes, uma solução de força bruta correta, bem explicada, com a ideia da otimização descrita e a complexidade certa, é avaliada melhor que uma solução ótima escrita em silêncio e com bugs. O processo conta.

**Exercício:** resolva o problema acima e mais dois fáceis (Valid Anagram e Contains Duplicate, no LeetCode) seguindo os sete passos por escrito, e grave-se explicando um deles em voz alta, em inglês, em até 15 minutos.

- [ ] Sei o que é avaliado numa entrevista de código
- [ ] Uso os sete passos em todos os problemas
- [ ] Pratico explicando em voz alta, em inglês
- [ ] Sei que um processo bem explicado vale mesmo sem a solução ótima

---

[← Índice](README.md) · [29.2 Complexidade e as coleções do Java →](02-complexidade-e-as-colecoes-do-java.md)
