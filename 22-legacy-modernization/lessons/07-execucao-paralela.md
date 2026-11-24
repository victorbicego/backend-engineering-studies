# 22.7 Execução paralela

Para funcionalidades críticas, em que um erro custa caro (um cálculo de juros, uma regra de elegibilidade para acordo, o valor de uma parcela), rode o sistema novo em **modo sombra** (*shadow mode*, ou *dark launch*) antes de confiar nele. É a variante "sombra" do **parallel run** (Sam Newman; Cartwright, Horn e Lewis): no parallel run completo, as duas implementações recebem o mesmo dado e uma reconciliação compara os resultados; no modo sombra, só o resultado do antigo chega ao usuário.

- O sistema **antigo continua respondendo** ao usuário, como sempre.
- O sistema **novo calcula o mesmo resultado em paralelo**, com as mesmas entradas.
- As **diferenças são registradas** para análise, sem nenhum efeito para o usuário.
- Só depois de um período sem divergências inexplicadas o novo assume.

```java
public Encargos calcularEncargos(Divida divida, LocalDate data) {
    var resultadoLegado = legado.calcularEncargos(divida, data);

    var entrada = EntradaEncargos.de(divida, data);          // record com uma cópia imutável dos dados da dívida: a thread sombra não lê o objeto mutável
    try {
        CompletableFuture.runAsync(() -> compararComNovo(entrada, resultadoLegado), executorSombra);   // não atrasa a resposta
    } catch (RejectedExecutionException e) {
        metricas.sombraDescartada("encargos");                // executor cheio: perde-se a amostra, não a resposta
    }

    return resultadoLegado;
}

private void compararComNovo(EntradaEncargos entrada, Encargos resultadoLegado) {
    try {
        var resultadoNovo = calculadoraNova.calcular(entrada.divida(), entrada.data());
        if (!resultadoNovo.equals(resultadoLegado)) {
            metricas.divergencia("encargos");
            log.warn("Divergência em encargos: divida={}, legado={}, novo={}",
                     entrada.divida().id(), resultadoLegado, resultadoNovo);
        } else {
            metricas.concordancia("encargos");
        }
    } catch (Exception e) {
        metricas.erro("encargos");
    }
}
```

Um erro no caminho novo só deixa de afetar o usuário por três razões, todas visíveis no código: o `try/catch` dentro da tarefa sombra; o `try/catch (RejectedExecutionException)` em volta do `runAsync`, porque um executor limitado com a política padrão (`AbortPolicy`) lançaria a exceção **na thread do usuário**; e o snapshot imutável da entrada, porque, se a thread sombra lesse a `divida` enquanto a requisição continua e a modifica, o novo calcularia sobre dados diferentes e geraria divergências falsas (ou até quebraria a resposta).

Cuidados:

- O caminho sombra **nunca** pode ter efeitos colaterais: enviar e-mails, cobrar, gravar dados oficiais, publicar eventos. Use versões "somente cálculo" ou desligue as escritas.
- Ele consome recursos: use amostragem se o volume for alto, e um executor separado com limite.
- Divergências precisam ser **analisadas**: algumas revelam bugs no código novo; outras revelam bugs antigos no legado, e aí o negócio decide qual comportamento é o correto.

O GitHub popularizou esse padrão com a biblioteca **Scientist**, que faz exatamente isso de forma genérica. Para leituras, uma alternativa sem código é o **espelhamento de tráfego** (*traffic mirroring*) na infraestrutura, como o `mirror` do Envoy e do Istio: a cópia da requisição vai para o sistema novo e a resposta dele é descartada (e a comparação, se houver, fica por sua conta).

**Comparar com `equals` basta?** Raramente. Resultados equivalentes podem diferir em detalhes irrelevantes (a ordem de uma lista, a escala de um `BigDecimal`: `10.5` e `10.50`, aula 5.3) e gerar falsos alarmes. Defina a comparação de acordo com o que importa para o negócio, e normalize antes de comparar. E guarde as entradas das divergências (sem dados pessoais desnecessários), para conseguir reproduzir cada uma depois.

**Por quanto tempo rodar em sombra?** Tempo suficiente para cobrir os ciclos do negócio: um fim de mês, os vencimentos do início do mês, um feriado, e os credores com regras especiais. Algumas semanas sem divergências inexplicadas é um bom critério; um único dia raramente é.

**Exercício:** reimplemente o cálculo de encargos do legado simulado no serviço novo e rode em modo sombra, com métricas de concordância. Introduza uma pequena diferença de arredondamento no código novo e encontre-a pelas métricas e logs.

- [ ] Sei implementar execução em modo sombra com segurança
- [ ] Sei analisar divergências e decidir o comportamento correto
- [ ] Sei definir uma comparação que ignora diferenças irrelevantes

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-17 — Fee calculation in shadow mode against legacy](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-17-fee-calculation-in-shadow-mode-against-legacy.md)

---

[← 22.6 Migração de dados](06-migracao-de-dados.md) · [← Índice](README.md) · [22.8 Decomposição de monólitos →](08-decomposicao-de-monolitos.md)
