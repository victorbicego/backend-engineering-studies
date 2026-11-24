# 4.6 Refatoração

Refatorar é mudar a estrutura do código **sem mudar o comportamento observável**, em passos pequenos e seguros. Não é reescrever, e não é adicionar funcionalidade ao mesmo tempo: Kent Beck chama isso de "dois chapéus". Ou você está refatorando, ou está mudando comportamento, nunca as duas coisas no mesmo passo. Misturar os dois torna impossível saber se um teste quebrou por causa da limpeza ou da funcionalidade nova.

## Por que refatorar

Código que funciona pode ser caro de mudar. Cada funcionalidade nova num código confuso leva mais tempo e tem mais chance de bug. Refatorar é investir para que a **próxima** mudança seja barata. É também a forma mais segura de melhorar um sistema existente, em contraste com reescrevê-lo do zero (aula 22.1).

## O ciclo seguro

1. **Proteção:** garanta testes que cubram o comportamento atual. Se não existirem, escreva **testes de caracterização**, que registram o que o código faz hoje, mesmo que pareça errado. Em código legado difícil de testar, procure uma **costura** (*seam*, termo de Michael Feathers em *Working Effectively with Legacy Code*): um ponto onde dá para trocar o comportamento sem editar o código ao redor (por exemplo, extrair uma dependência para uma interface e passar um fake pelo construtor).
2. **Um passo pequeno:** uma transformação de cada vez.
3. **Rodar os testes.**
4. **Commitar.** Commits pequenos permitem voltar atrás com facilidade e deixam o code review mais simples.

```java
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class CalculadoraLegadaCaracterizacaoTest {
    CalculadoraLegada calculadoraLegada = new CalculadoraLegada();

    // Teste de caracterização: descobrir o comportamento atual, sem julgar
    @Test
    void caracteriza_calculo_atual_de_multa() {
        var resultado = calculadoraLegada.multa(new BigDecimal("1000.00"), 45);
        assertThat(resultado).isEqualByComparingTo("23.00");   // valor obtido rodando o código atual
    }
}
```

**E se o teste de caracterização revelar um bug?** Não corrija durante a refatoração. Registre o bug (um ticket, um comentário no teste) e mantenha o comportamento atual até terminar. Depois, corrija num passo separado, com um teste que descreve o comportamento correto. Às vezes o "bug" é uma regra de negócio que alguém depende; mudar sem conversar pode ser pior.

Para código com muitos caminhos, os testes de caracterização podem ser gerados em lote: rode o código com muitas combinações de entrada e guarde as saídas (*approval testing* ou *golden master*). Qualquer diferença depois da refatoração aparece na comparação. Para saber se esses testes são **fortes o bastante**, rode *mutation testing* (aula 5.7): se um mutante sobrevive, há comportamento que a rede de segurança não cobre.

## As refatorações mais usadas

Todas existem como ação automática nas IDEs, e as automáticas são muito mais seguras que editar à mão (a IDE atualiza todos os usos e não esquece nenhum):

- **Extract method / extract variable:** dar nome a um trecho ou a uma expressão.
- **Extract class:** separar responsabilidades de uma classe grande.
- **Move method:** levar um método para a classe cujos dados ele usa (resolve *feature envy*).
- **Rename:** o mais simples e um dos mais valiosos.
- **Inline:** o contrário de extract, quando uma indireção não ajuda.
- **Introduce parameter object:** agrupar parâmetros que andam juntos.
- **Replace conditional with polymorphism** (ou com sealed types e switch, aula 1.4).
- **Replace magic number with constant.**
- **Extract interface:** para inverter uma dependência (aula 4.2).

```java
import java.math.BigDecimal;

class CobrancaAntes {
    void processar(DividaLegada d) {
        // Antes: o que significa cada parte?
        if (d.getDiasAtraso() > 30 && d.getValor().compareTo(new BigDecimal("50")) > 0 && !d.isContestada()) {
            iniciarCobrancaExtrajudicial(d);
        }
    }
    void iniciarCobrancaExtrajudicial(DividaLegada d) { /* ... */ }
}

class CobrancaDepois {
    void processar(Divida d) {
        // Depois de extract method e constantes: o código conta a regra de negócio
        if (d.elegivelParaCobrancaExtrajudicial()) {
            iniciarCobrancaExtrajudicial(d);
        }
    }
    void iniciarCobrancaExtrajudicial(Divida d) { /* ... */ }
}

record Divida(int diasAtraso, Dinheiro valor, boolean contestada) {
    static final int PRAZO_MINIMO_DIAS = 30;
    static final Dinheiro VALOR_MINIMO = Dinheiro.de("50");

    boolean elegivelParaCobrancaExtrajudicial() {
        return diasAtraso > PRAZO_MINIMO_DIAS && valor.maiorQue(VALOR_MINIMO) && !contestada;
    }
}
```

## Refatorações maiores

Mudanças que atravessam muitas classes (trocar uma biblioteca, mudar o modelo de um agregado) não cabem num passo. Técnicas que mantêm o sistema funcionando o tempo todo:

- **Parallel change (expand/contract):** *expandir* (criar a estrutura nova ao lado da antiga), *migrar* os usos aos poucos e *contrair* (remover a antiga no fim). Serve para métodos e classes, para APIs públicas e também para o schema do banco (adicionar a coluna nova, migrar, remover a antiga).
- **Branch by abstraction** (aula 22.5): uma interface na frente da implementação antiga, uma implementação nova atrás dela, e uma troca controlada.
- **Pull requests pequenos e sequenciais**, cada um deixando o código funcionando e os testes verdes.

## Quando refatorar

Refatoração não é um projeto separado que precisa de aprovação. Siga a "regra do escoteiro": deixe o código um pouco melhor do que encontrou sempre que precisar mexer nele. A recomendação mais útil é de Kent Beck: **"primeiro torne a mudança fácil (isso pode ser difícil), depois faça a mudança fácil"**. Antes de adicionar uma funcionalidade a um código confuso, refatore só o necessário para que ela se encaixe naturalmente.

Refatorações grandes, que levam semanas, precisam de outra conversa: elas competem com funcionalidades e devem ser justificadas pelo impacto no negócio (aula 27.5).

**Quando não refatorar:** código que vai ser descartado em breve, código que ninguém altera (o ganho só aparece quando alguém muda), e código sem nenhuma forma de verificar o comportamento, quando não for possível escrever testes antes. Há uma exceção: as refatorações **automáticas** da IDE (rename, extract method, move) são seguras mesmo sem testes, porque são transformações verificadas pela ferramenta; o que fica arriscado sem testes é a refatoração manual.

**Exercício:** faça o kata **Gilded Rose** em Java: primeiro escreva testes de caracterização até ter confiança; depois refatore em passos pequenos, com um commit por passo; por fim adicione a funcionalidade nova do kata. Revise o histórico de commits e veja se cada passo manteve os testes verdes.

- [ ] Sei separar refatoração de mudança de comportamento
- [ ] Sei escrever testes de caracterização e o que fazer quando eles revelam um bug
- [ ] Sei executar as refatorações básicas com a IDE
- [ ] Sei fazer refatorações grandes sem quebrar o sistema no meio do caminho
- [ ] Sei quando vale e quando não vale refatorar

---

[← 4.5 Code smells](05-code-smells.md) · [← Índice](README.md) · [4.7 Princípios práticos →](07-principios-praticos.md)
