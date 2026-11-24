# 10.4 Modelos de consistência

Um modelo de consistência define o que um leitor pode ver depois de escritas, especialmente quando há réplicas. Eles não formam uma única escada: há garantias **globais**, que valem para todos os clientes e podem ser ordenadas da mais forte à mais fraca, e garantias **de sessão**, que valem para um cliente e não são comparáveis entre si.

**Garantias globais (da mais forte à mais fraca):**

| Modelo | Garantia | Exemplo de violação que ele impede |
| --- | --- | --- |
| Serializabilidade estrita (*strict serializable*) | Transações com várias operações se comportam como se rodassem uma de cada vez, numa ordem que respeita o tempo real (é o `SERIALIZABLE` somado à linearizabilidade; o Spanner oferece isso) | Duas transações concorrentes aprovarem o mesmo desconto, ou uma transação que terminou não ser vista por outra que começou depois |
| Linearizabilidade | Para **uma operação sobre um dado**: o sistema se comporta como se houvesse uma única cópia; após uma escrita terminar, todas as leituras veem o valor novo | Dois operadores verem saldos diferentes ao mesmo tempo |
| Consistência sequencial | Todos veem as operações na mesma ordem total, que respeita a ordem de cada cliente, mas não precisa respeitar o tempo real: uma leitura pode devolver um valor "do passado" | Dois clientes verem as mesmas escritas em ordens diferentes |
| Consistência causal | Eventos que dependem um do outro são vistos na mesma ordem por todos; eventos independentes podem ser vistos em ordens diferentes | Ver a resposta de um comentário antes do comentário |
| Consistência eventual | Se as escritas pararem, em algum momento todas as cópias convergem | (não diz quando, nem o que se vê até lá) |

**Garantias de sessão (sobre o que um mesmo usuário enxerga):**

| Modelo | Garantia | Exemplo de violação que ele impede |
| --- | --- | --- |
| Read-your-writes | Cada usuário sempre vê as suas próprias escritas | O devedor paga e a tela não mostra o pagamento |
| Monotonic reads | Um usuário nunca vê os dados "voltarem no tempo" | Ver o pagamento, recarregar e ele sumir (leu de outra réplica, mais atrasada) |
| Monotonic writes | As escritas de um usuário são aplicadas na ordem em que ele as fez | O "pagamento parcial" ser aplicado antes da "negociação" que o originou |
| Writes-follow-reads | Uma escrita feita depois de uma leitura é ordenada depois do que foi lido | Uma resposta ser aplicada antes da mensagem que ela responde |

A consistência causal **inclui** essas quatro garantias de sessão: um sistema causal dá read-your-writes, monotonic reads, monotonic writes e writes-follow-reads para todos. Já um sistema só eventual pode não dar nenhuma delas, e por isso as técnicas da próxima seção existem.

**Não confunda com o "C" do ACID.** No ACID, consistência significa que as restrições do banco valem ao fim da transação (aula 7.4). Aqui, consistência é sobre o que leitores veem quando há várias cópias. São conceitos diferentes com o mesmo nome. Também não confunda linearizabilidade com o isolamento `SERIALIZABLE`: um fala de uma operação sobre um dado com várias cópias; o outro, de transações com várias operações. Ele é um nível de **isolamento** (como o *snapshot isolation*, aula 7.4), não diz nada sobre tempo real; só a serializabilidade estrita junta os dois mundos.

## Escolhendo por funcionalidade

Modelos mais fortes custam mais latência e disponibilidade. Por isso, escolha por **funcionalidade**, não pelo sistema inteiro: o saldo devedor usado para decidir um acordo pede consistência forte; o contador de visualizações de um relatório aceita consistência eventual; a tela do próprio devedor precisa pelo menos de read-your-writes.

Uma boa pergunta para decidir: **o que acontece de errado se esta leitura vier alguns segundos atrasada?** Se a resposta for "uma decisão de negócio errada" (aprovar um desconto acima do limite, cobrar uma parcela já paga), a leitura precisa vir do líder, dentro da transação. Se for "o usuário vê um número levemente desatualizado num painel", consistência eventual basta. Se for "o usuário acha que a ação dele não funcionou e repete", read-your-writes resolve.

**Consistência eventual não é "às vezes errado para sempre".** As cópias convergem, normalmente em milissegundos. O risco está nas decisões tomadas durante a janela de atraso, e na experiência do usuário nesse intervalo.

## Técnicas

Técnicas comuns para read-your-writes e monotonic reads sem consistência forte: ler do líder por alguns segundos após uma escrita do mesmo usuário; "fixar" cada usuário numa réplica; ou enviar ao cliente a versão (ou posição no WAL) da escrita e só ler de réplicas que já a alcançaram.

No PostgreSQL, a posição no WAL é o LSN: depois da escrita, a aplicação obtém `pg_current_wal_lsn()` e o guarda (num cookie ou na sessão); antes de ler de uma réplica, verifica `pg_last_wal_replay_lsn()` nela. Se a réplica ainda não alcançou, lê do líder ou espera um pouco. É mais trabalho, mas permite usar réplicas sem que o usuário perceba o atraso.

A alternativa sem código é configurar o PostgreSQL com `synchronous_commit = remote_apply` (aula 10.3): a escrita só é confirmada depois de aplicada na réplica síncrona, então uma leitura nela já vê o dado. O custo é a latência de cada escrita, e só vale para as réplicas listadas como síncronas.

O mesmo problema existe fora do banco: um cache (tópico 11), um índice de busca alimentado por eventos ou um modelo de leitura de CQRS (aula 9.10) são "réplicas" com atraso. A técnica mais simples para a interface é mostrar o resultado devolvido pela própria escrita, em vez de ler de novo de uma fonte atrasada.

**Exercício:** para cinco funcionalidades do seu sistema, defina o modelo de consistência mínimo necessário e justifique. Implemente read-your-writes no projeto integrador para a tela de pagamentos.

- [ ] Sei explicar cada modelo com um exemplo
- [ ] Sei a diferença entre garantias globais e garantias de sessão, e que a causal inclui as de sessão
- [ ] Sei escolher o modelo necessário para cada funcionalidade
- [ ] Sei implementar read-your-writes com réplicas
- [ ] Sei a diferença entre a consistência do ACID e a dos modelos de replicação

**Versões verificadas em nov/2026:** PostgreSQL 18 e 19 (`pg_current_wal_lsn()`, `pg_last_wal_replay_lsn()`, `synchronous_commit = remote_apply`)

---

[← 10.3 Replicação](03-replicacao.md) · [← Índice](README.md) · [10.5 CAP e PACELC →](05-cap-e-pacelc.md)
