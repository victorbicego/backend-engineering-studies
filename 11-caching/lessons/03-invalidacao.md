# 11.3 Invalidação

Manter o cache correto é a parte difícil. As formas de invalidar:

- **TTL (tempo de vida):** o dado expira depois de um tempo. Simples, e define o **atraso máximo** que o negócio aceita.
- **Invalidação explícita:** quando o dado muda, a aplicação apaga a chave. Prefira **apagar** a atualizar o valor no cache: atualizar pode gravar valores fora de ordem quando duas escritas concorrem.
- **Invalidação por evento:** quando o dado muda em outro serviço (ou em outra instância), um evento avisa todos os interessados para descartarem a chave.
- **Versionamento de chave:** inclua uma versão na chave (`credor:42:v7`). Ao alterar, a versão muda e os dados antigos simplesmente deixam de ser lidos, expirando sozinhos.

Existe uma frase famosa, atribuída a Phil Karlton: "só existem duas coisas difíceis em ciência da computação: invalidação de cache e dar nomes às coisas". Ela é engraçada porque é verdade: um cache é uma cópia, e manter cópias coerentes é o mesmo problema da replicação (aula 10.3), sem as garantias de um banco.

```java
@Transactional
public void atualizarTaxa(String credorId, BigDecimal novaTaxa) {
    credorRepo.atualizarTaxa(credorId, novaTaxa);
    eventos.publishEvent(new CredorAlterado(credorId));
}

@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)   // só depois que o banco confirmou
void invalidar(CredorAlterado e) {
    redis.delete("credor:" + e.credorId());
    // e, para os caches locais de outros pods, um evento no Kafka ou no Redis pub/sub
}
```

Combine sempre a invalidação explícita com um **TTL de segurança**: se uma invalidação se perder (o pod caiu, o evento falhou), o TTL limita quanto tempo o erro dura. Invalidar **depois do commit** é importante: invalidar antes deixa uma janela em que outra requisição lê o valor antigo do banco e o grava de novo no cache.

**O limite desse desenho:** o `@TransactionalEventListener` é um evento **em memória**, dentro do mesmo processo. Se o pod morrer entre o commit e a execução do listener, a invalidação se perde, e é por isso (e não por preciosismo) que o TTL de segurança é obrigatório. Além disso, o listener só dispara quando há uma transação ativa; sem ela, o evento é descartado, a menos que você use `fallbackExecution = true`. A forma **durável** é o Outbox (aula 9.5): grave o evento "credor alterado" na tabela de outbox, na mesma transação da alteração, e deixe um relay publicá-lo; quem consome o evento invalida o cache, e nenhuma invalidação se perde. Uma variante é a invalidação por CDC (change data capture): uma ferramenta lê o log do banco e publica as mudanças, o que cobre até alterações feitas fora da aplicação.

**Por que o TTL define o atraso máximo?** Porque, sem nenhuma invalidação, o valor antigo é servido no máximo pelo tempo do TTL. Por isso, comece perguntando ao negócio quanto atraso é aceitável para aquele dado ("a taxa nova pode levar 5 minutos para valer?"), e use isso como TTL. Se a resposta for "nenhum atraso", talvez o dado não deva ser cacheado, ou precise de uma estratégia mais forte, como a versão da chave.

**Mudanças feitas fora da aplicação** (um script SQL, uma correção manual no banco, outro sistema que escreve na mesma tabela) não disparam nenhuma invalidação feita pelo código. Sem CDC, o TTL é a única proteção nesses casos, e isso deve estar no runbook: "depois de alterar dados de credores pelo banco, limpe o cache ou espere 10 minutos".

**Versionamento de chave na prática:** guarde um número de versão por credor (no banco, ou num contador no Redis), incrementado a cada alteração. A leitura monta a chave com a versão atual. O custo é uma leitura a mais para descobrir a versão; o ganho é que nunca se lê um valor antigo, e não é preciso apagar nada. Funciona bem para conjuntos de dados que mudam juntos (`tabelas-juros:v42` para todas as tabelas).

**Exercício:** implemente a invalidação dos credores por evento após o commit, com TTL de segurança. Escreva um teste que altera a taxa e verifica que a próxima leitura já traz o valor novo, e outro que simula a perda do evento e verifica que o valor se corrige no TTL.

- [ ] Sei combinar invalidação explícita e TTL
- [ ] Sei por que apagar é mais seguro que atualizar o cache
- [ ] Sei por que invalidar depois do commit
- [ ] Sei que o evento em memória pode se perder e que o Outbox é a forma durável
- [ ] Defino o TTL a partir do atraso aceitável para o negócio
- [ ] Sei que mudanças feitas fora da aplicação dependem do TTL (ou de CDC)

**Versões verificadas em nov/2026:** Java 25, Spring Framework 7.1

---

[← 11.2 Estratégias de cache](02-estrategias-de-cache.md) · [← Índice](README.md) · [11.4 Políticas de remoção →](04-politicas-de-remocao.md)
