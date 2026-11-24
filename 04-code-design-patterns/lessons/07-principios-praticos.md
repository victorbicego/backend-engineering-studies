# 4.7 Princípios práticos

Além de SOLID, alguns princípios curtos guiam decisões de design do dia a dia. Todos são fáceis de enunciar e fáceis de aplicar errado, por isso esta aula foca nas armadilhas de cada um.

## DRY (Don't Repeat Yourself)

A definição original, do livro *The Pragmatic Programmer*, é: "todo **conhecimento** deve ter uma representação única e sem ambiguidades no sistema". DRY é sobre conhecimento, não sobre texto.

- Se a regra "juros começam no dia seguinte ao vencimento" está escrita em três lugares, é duplicação de conhecimento: quando a regra mudar, alguém vai esquecer uma das cópias. Junte num lugar só.
- Se duas funções têm **código parecido** mas representam **regras de negócio diferentes** (o cálculo de multa de pessoa física e de empresa, que por acaso hoje são iguais), elas devem continuar separadas, porque vão evoluir de forma diferente. Juntá-las cria um acoplamento falso, e cedo ou tarde aparece um `if (tipo == X)` no meio do código "reaproveitado", que fica pior que a duplicação original.

A **regra de três** ajuda: espere a terceira repetição antes de abstrair. Com três exemplos, fica mais claro o que realmente é comum. Uma frase conhecida de Sandi Metz resume: "duplicação é muito mais barata que a abstração errada".

## YAGNI (You Aren't Gonna Need It)

Não construa para requisitos que não existem. Generalizações "para o futuro" (um sistema de plugins para três regras, uma camada para trocar de banco que ninguém vai trocar) quase sempre adivinham errado o futuro, e o código paga o custo de complexidade todos os dias até lá.

YAGNI **não** significa ignorar o design. Código bem estruturado (coeso, pouco acoplado, testado) é fácil de estender quando a necessidade aparece; é isso que permite não construir antes. E algumas decisões são caras de mudar depois (o formato de um evento público, o modelo de dados central, o contrato de uma API externa); nelas, vale pensar no futuro desde já (tópico 24).

## KISS (Keep It Simple)

A solução mais simples que resolve o problema atual, sem truques. "Simples" não é "fácil de escrever": é fácil de **entender e mudar**. Às vezes a solução simples dá mais trabalho no começo (modelar um tipo em vez de usar uma `String`). Um bom teste: uma pessoa nova no time entende o código sem você explicar?

## Tell, Don't Ask

Peça ao objeto para fazer algo, em vez de pegar os seus dados e decidir do lado de fora. Assim a regra fica junto dos dados que ela usa, e o objeto pode proteger as suas invariantes.

```java
import java.math.BigDecimal;
import java.time.LocalDate;

class UsoAsk {
    void aplicar(FaturaMutavel fatura, LocalDate hoje) {
        // Ask: a regra fica fora do objeto e se espalha pelo código
        if (fatura.getStatus() == StatusFatura.ABERTA && fatura.getVencimento().isBefore(hoje)) {
            fatura.setValor(fatura.getValor().multiply(new BigDecimal("1.02")));
            fatura.setStatus(StatusFatura.VENCIDA);
        }
    }
}

class UsoTell {
    void aplicar(Fatura fatura, LocalDate hoje) {
        // Tell: o objeto protege as suas regras
        fatura.aplicarVencimento(hoje);
    }
}
```

No estilo "ask", qualquer código pode deixar a fatura num estado inválido usando os setters, e a regra tende a ser copiada para outros lugares (violando DRY). No estilo "tell", só existe um caminho, e ele é testado uma vez.

**E a orientação a dados da aula 1.4, que deixa as funções fora dos records?** As duas ideias convivem: cálculos e projeções sobre valores imutáveis podem ficar fora; **mudanças de estado** de objetos com invariantes (faturas, acordos, cobranças) devem ficar dentro deles (aula 21.9).

## Command–Query Separation

Parceiro natural do Tell, Don't Ask, o princípio de Bertrand Meyer diz que um método ou **muda o estado** (comando, devolve `void`) ou **responde uma pergunta** (consulta, não muda nada), e não os dois. Consultas sem efeito colateral podem ser chamadas, repetidas e testadas à vontade; um `getSaldo()` que também registra um acesso surpreende quem o chama. Há exceções pragmáticas (`Map.remove` e `Queue.poll` devolvem o que removeram), mas como padrão ajuda a manter o código previsível.

## Lei de Demeter

Um método deve falar apenas com os seus "vizinhos diretos": os próprios campos, os parâmetros recebidos e os objetos que ele cria. Deve evitar cadeias como `a.getB().getC().fazer()`, porque cada ponto a mais na cadeia é mais um acoplamento a uma estrutura interna (aula 4.1).

A regra é sobre **navegar em objetos**, não sobre contar pontos. Cadeias de builders, streams e APIs fluentes (`lista.stream().filter(...).map(...).toList()`) não violam a lei: cada chamada devolve um objeto feito para ser usado assim. E records de dados (DTOs) existem justamente para expor os seus dados; navegar num DTO de resposta é normal.

## Parse, don't validate

Em vez de validar uma `String` e continuar carregando uma `String`, **converta** a entrada num tipo que só existe quando é válido (`Cpf`, `Iban`, aula 4.5) e use esse tipo daí em diante: o resto do código não precisa revalidar, e o compilador impede passar um valor não verificado. É o mesmo raciocínio do `Optional` e da nulabilidade da aula 4.9: empurrar a verificação para a borda do sistema.

## Como usar estes princípios

Eles às vezes se contradizem: DRY empurra para abstrair, YAGNI e KISS empurram para não abstrair. Não existe fórmula; existe julgamento, que melhora com a pergunta da aula 4.1: **qual mudança provável fica mais fácil ou mais difícil com esta decisão?**

**Exercício:** encontre duas abstrações no seu código que juntam casos que deveriam estar separados (DRY mal aplicado) e duas regras de negócio implementadas no estilo "ask". Reescreva uma de cada.

- [ ] Sei diferenciar duplicação de código e duplicação de conhecimento
- [ ] Aplico YAGNI e KISS sem deixar de pensar no design, e sei quais decisões merecem pensar no futuro
- [ ] Aplico Tell, Don't Ask e a Lei de Demeter no modelo de domínio
- [ ] Sei o que é Command–Query Separation e a ideia de "parse, don't validate"
- [ ] Sei quando uma cadeia de chamadas não viola a Lei de Demeter

---

[← 4.6 Refatoração](06-refatoracao.md) · [← Índice](README.md) · [4.8 Tratamento de erros →](08-tratamento-de-erros.md)
