# 10.4 Modelos de consistência

Um modelo de consistência define o que um leitor pode ver depois de escritas, especialmente quando há réplicas. Do mais forte ao mais fraco:

| Modelo | Garantia | Exemplo de violação que ele impede |
| --- | --- | --- |
| Linearizabilidade | O sistema se comporta como se houvesse uma única cópia; após uma escrita terminar, todas as leituras veem o valor novo | Dois operadores verem saldos diferentes ao mesmo tempo |
| Consistência causal | Eventos que dependem um do outro são vistos na mesma ordem por todos | Ver a resposta de um comentário antes do comentário |
| Read-your-writes | Cada usuário sempre vê as suas próprias escritas | O devedor paga e a tela não mostra o pagamento |
| Monotonic reads | Um usuário nunca vê os dados "voltarem no tempo" | Ver o pagamento, recarregar e ele sumir (leu de outra réplica, mais atrasada) |
| Consistência eventual | Se as escritas pararem, em algum momento todas as cópias convergem | (não diz quando, nem o que se vê até lá) |

**Não confunda com o "C" do ACID.** No ACID, consistência significa que as restrições do banco valem ao fim da transação (aula 7.4). Aqui, consistência é sobre o que leitores veem quando há várias cópias. São conceitos diferentes com o mesmo nome. Também não confunda linearizabilidade com o isolamento `SERIALIZABLE`: um fala de uma operação sobre um dado com várias cópias; o outro, de transações com várias operações.

## Escolhendo por funcionalidade

Modelos mais fortes custam mais latência e disponibilidade. Por isso, escolha por **funcionalidade**, não pelo sistema inteiro: o saldo devedor usado para decidir um acordo pede consistência forte; o contador de visualizações de um relatório aceita consistência eventual; a tela do próprio devedor precisa pelo menos de read-your-writes.

Uma boa pergunta para decidir: **o que acontece de errado se esta leitura vier alguns segundos atrasada?** Se a resposta for "uma decisão de negócio errada" (aprovar um desconto acima do limite, cobrar uma parcela já paga), a leitura precisa vir do líder, dentro da transação. Se for "o usuário vê um número levemente desatualizado num painel", consistência eventual basta. Se for "o usuário acha que a ação dele não funcionou e repete", read-your-writes resolve.

**Consistência eventual não é "às vezes errado para sempre".** As cópias convergem, normalmente em milissegundos. O risco está nas decisões tomadas durante a janela de atraso, e na experiência do usuário nesse intervalo.

## Técnicas

Técnicas comuns para read-your-writes e monotonic reads sem consistência forte: ler do líder por alguns segundos após uma escrita do mesmo usuário; "fixar" cada usuário numa réplica; ou enviar ao cliente a versão (ou posição no WAL) da escrita e só ler de réplicas que já a alcançaram.

No PostgreSQL, a posição no WAL é o LSN: depois da escrita, a aplicação obtém `pg_current_wal_lsn()` e o guarda (num cookie ou na sessão); antes de ler de uma réplica, verifica `pg_last_wal_replay_lsn()` nela. Se a réplica ainda não alcançou, lê do líder ou espera um pouco. É mais trabalho, mas permite usar réplicas sem que o usuário perceba o atraso.

O mesmo problema existe fora do banco: um cache (tópico 11), um índice de busca alimentado por eventos ou um modelo de leitura de CQRS (aula 9.10) são "réplicas" com atraso. A técnica mais simples para a interface é mostrar o resultado devolvido pela própria escrita, em vez de ler de novo de uma fonte atrasada.

**Exercício:** para cinco funcionalidades do seu sistema, defina o modelo de consistência mínimo necessário e justifique. Implemente read-your-writes no projeto integrador para a tela de pagamentos.

- [ ] Sei explicar cada modelo com um exemplo
- [ ] Sei escolher o modelo necessário para cada funcionalidade
- [ ] Sei implementar read-your-writes com réplicas
- [ ] Sei a diferença entre a consistência do ACID e a dos modelos de replicação

---

[← 10.3 Replicação](03-replicacao.md) · [← Índice](README.md) · [10.5 CAP e PACELC →](05-cap-e-pacelc.md)
