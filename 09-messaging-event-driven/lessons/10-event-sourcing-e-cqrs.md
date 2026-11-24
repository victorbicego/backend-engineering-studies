# 9.10 Event sourcing e CQRS

No modelo tradicional, o banco guarda o **estado atual** (o saldo é 70). No **event sourcing**, o banco guarda a **sequência de eventos** que aconteceram (criada com 100; débito de 50; crédito de 20), e o estado atual é calculado reproduzindo os eventos. Os eventos nunca são alterados ou apagados; correções são feitas com novos eventos.

É exatamente como a contabilidade funciona há séculos: ninguém apaga um lançamento errado no livro-razão; faz-se um lançamento de estorno. O saldo é sempre a soma dos lançamentos.

```java
sealed interface EventoConta permits ContaAberta, Debitado, Creditado {}
record ContaAberta(BigDecimal saldoInicial) implements EventoConta {}
record Debitado(BigDecimal valor) implements EventoConta {}
record Creditado(BigDecimal valor) implements EventoConta {}

// O estado atual é a aplicação de todos os eventos, em ordem
BigDecimal saldo(List<EventoConta> eventos) {
    BigDecimal saldo = BigDecimal.ZERO;
    for (var e : eventos) {
        saldo = switch (e) {
            case ContaAberta(var inicial) -> inicial;
            case Debitado(var v)          -> saldo.subtract(v);
            case Creditado(var v)         -> saldo.add(v);
        };
    }
    return saldo;
}
```

## Como a escrita funciona

Para executar um comando ("debitar 30"), o agregado é reconstruído a partir dos seus eventos, valida a regra ("há saldo suficiente?") e, se tudo estiver certo, produz novos eventos, que são acrescentados ao *event store*. A concorrência é controlada pela versão: o evento novo só é gravado se a última versão do agregado ainda for a que foi lida (o mesmo lock otimista da aula 7.5). Num PostgreSQL, isso é uma tabela de eventos com uma restrição única em `(agregado_id, versao)`.

Os eventos gravados podem ser publicados para outros serviços, mas atenção: os eventos internos do event store e os eventos publicados para fora (aula 9.8) não precisam ser os mesmos. Os internos são detalhes do modelo e mudam com ele; os públicos são contratos.

## Vantagens e custos

Vantagens: auditoria completa e confiável por construção; possibilidade de reconstruir o estado em qualquer momento do passado ("qual era o saldo da dívida em 31 de março?"); e de criar novos modelos de leitura a partir de todo o histórico. Custos: complexidade bem maior; evolução de eventos antigos (eventos gravados há anos com formatos antigos precisam continuar sendo lidos); snapshots para não reprocessar milhares de eventos a cada leitura; e consultas exigem modelos de leitura separados.

Alguns dos custos em mais detalhe:

- **Evolução de eventos:** como eventos não são alterados, um evento `Debitado` gravado em 2024 continua existindo com o formato de 2024. O código precisa ler todas as versões, normalmente convertendo as antigas para a atual na leitura (*upcasting*).
- **Snapshots:** uma dívida com 5.000 eventos não pode ser reconstruída do zero a cada comando. Um snapshot guarda o estado na versão N, e só os eventos posteriores são aplicados. Snapshots são uma otimização, e podem ser apagados e recriados.
- **Consultas:** "todas as dívidas com saldo acima de 1.000 euros" é impossível de responder diretamente no event store. É preciso um modelo de leitura, uma tabela comum atualizada a partir dos eventos (abaixo).
- **Dados pessoais:** eventos imutáveis e o direito ao esquecimento são difíceis de conciliar. O crypto-shredding (aula 9.8) é a solução habitual.
- **Corrigir um bug** que gerou eventos errados exige eventos de correção, não um `UPDATE`.

## CQRS

**CQRS** (Command Query Responsibility Segregation) separa o modelo de escrita do modelo de leitura. Combina naturalmente com event sourcing (os eventos alimentam os modelos de leitura), mas pode ser usado sozinho, como no tópico 13.

Com event sourcing, um processo (o *projetor*) consome os eventos e mantém tabelas otimizadas para cada consulta: uma com o saldo atual de cada dívida, outra com o resumo por credor, outra para a tela do operador. Cada modelo de leitura pode ser apagado e reconstruído do zero, reprocessando todos os eventos; é assim que se cria uma tela nova com dados de todo o histórico.

O custo é a consistência eventual entre a escrita e a leitura: depois de um comando, a tela pode mostrar o dado antigo por alguns instantes. Telas que precisam mostrar o resultado imediato podem usar o resultado do próprio comando, ou esperar a projeção alcançar a versão gravada.

## Event store na prática

As perguntas que aparecem assim que se sai do exemplo:

- **Posso usar o Kafka como event store?** Não como o store principal. Faltam duas coisas essenciais: a **concorrência otimista por agregado** (o Kafka não recusa um evento porque a "versão 7" daquele agregado já existe) e a **leitura eficiente por chave** (para reconstruir uma dívida, você teria que ler a partição inteira e filtrar). O Kafka é ótimo para **distribuir** os eventos depois de gravados; o store costuma ser um banco (uma tabela no PostgreSQL) ou uma ferramenta dedicada.
- **Como os eventos saem do store para os outros serviços?** Com as mesmas técnicas do tópico: um Outbox (aula 9.5), CDC sobre a tabela de eventos, ou as *subscriptions* que ferramentas dedicadas oferecem. Nunca gravando no store e publicando no Kafka em seguida (dual write).
- **Como o projetor sabe de onde continuar?** Ele guarda um **checkpoint** (a posição do último evento processado) e, de preferência, o atualiza na mesma transação em que altera a tabela de leitura. Sem isso, ele precisa ser idempotente, porque vai reprocessar eventos depois de uma falha (aula 9.6).
- **Quanto custa reconstruir uma projeção?** Reprocessar milhões de eventos pode levar horas. A prática é construir a projeção nova em paralelo (numa tabela nova), esperar que ela alcance o presente e então trocar a leitura para ela, sem tirar a antiga do ar.
- **Ferramentas:** no ecossistema Java, o **Axon Framework** é o mais conhecido; há stores dedicados como o **KurrentDB** (antigo EventStoreDB); no .NET, o **Marten** usa o PostgreSQL como event store. Para um primeiro uso, uma tabela no PostgreSQL com a restrição única em `(agregado_id, versao)` resolve, e ensina o que as ferramentas automatizam.

**CQRS sem event sourcing** é bem mais comum e mais simples: o mesmo banco, com o modelo de domínio (JPA) para escrever e consultas SQL diretas ou views para ler (aula 6.5). Ou uma réplica e um índice de busca para leitura. Nem todo CQRS precisa de dois bancos.

## Quando usar

Use event sourcing quando o **histórico é o próprio negócio**: contabilidade, sistemas financeiros com exigência de auditoria regulatória, o histórico completo de cada interação com um devedor. Para a maioria dos sistemas, uma **tabela de auditoria**, o **Hibernate Envers** (que grava automaticamente uma versão de cada entidade alterada) ou tabelas temporais resolvem as necessidades de histórico com muito menos custo. O Outbox, por outro lado, **não** é histórico: ele é um mecanismo de transporte, e as linhas são apagadas depois de publicadas.

Um bom meio-termo é aplicar event sourcing a **uma parte** do sistema, onde ele realmente compensa (o saldo e os lançamentos de cada dívida, por exemplo), e manter o resto com o modelo tradicional. Não precisa ser uma decisão para o sistema inteiro.

**Exercício:** implemente o saldo de uma dívida com event sourcing: eventos de lançamento, juros, pagamento e estorno; reconstrução do estado; uma consulta "saldo em uma data passada"; e um snapshot a cada 100 eventos. Compare com a versão tradicional em complexidade e em capacidade de responder perguntas sobre o passado.

- [ ] Sei explicar event sourcing e seus custos
- [ ] Sei a relação entre event sourcing e CQRS
- [ ] Sei quando event sourcing vale a pena e quando não
- [ ] Sei como a concorrência é controlada no event store
- [ ] Sei que CQRS não exige event sourcing nem dois bancos
- [ ] Sei por que o Kafka não serve como event store principal, e como publicar e projetar os eventos com checkpoint

**Versões verificadas em nov/2026:** Java 25 (record patterns e `switch` exaustivo)

---

[← 9.9 Sagas](09-sagas.md) · [← Índice](README.md)
