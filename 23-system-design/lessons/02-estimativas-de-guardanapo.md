# 23.2 Estimativas de guardanapo

As estimativas não precisam ser exatas: o objetivo é saber se o problema cabe numa máquina, em algumas, ou exige um sistema distribuído, e qual componente vai sofrer primeiro. Números de referência para ter na cabeça (ordem de grandeza):

| Operação | Tempo aproximado |
| --- | --- |
| Acesso à memória | 100 ns |
| Ler 1 MB sequencial da memória | cerca de 10 a 50 µs |
| Leitura aleatória de SSD | 100 µs |
| Ida e volta dentro do mesmo datacenter | 0,5 ms |
| Ler 1 MB sequencial de SSD | cerca de 1 ms |
| Consulta simples indexada no banco | 1 a 5 ms |
| Ida e volta Europa–EUA | 80 a 150 ms |

**Por que essas ordens de grandeza importam?** Porque elas mostram onde o tempo vai: uma ida e volta na rede custa o mesmo que milhares de acessos à memória, e uma chamada entre continentes, o mesmo que dezenas (até cerca de 100) de consultas simples ao banco. Um desenho que faz dez chamadas de rede em sequência por requisição já gasta dezenas de milissegundos antes de qualquer processamento (aula 10.1).

Conversões úteis:

- Um dia tem cerca de **100 mil segundos** (86.400). Então 1 milhão de requisições por dia ≈ 12 por segundo; 100 milhões ≈ 1.200 por segundo, **em média**.
- **Picos** costumam ser de 3 a 10 vezes a média (e no domínio de cobrança, o início do mês concentra muito).
- **Armazenamento:** 1 milhão de registros de 1 KB = 1 GB; multiplique pelo tempo de retenção e pelas réplicas (e some os índices).
- **Banda:** vazão × tamanho da mensagem. Como referência, um link de 1 Gbps carrega cerca de 125 MB/s. Se a conta der uma fração disso, a rede não é o problema; se der perto, ela é.
- **Razão leitura:escrita:** diz para onde o desenho deve pender (um encurtador de URL tem muito mais leituras que escritas, algo como 100:1, e pede cache; um registro de eventos é quase só escrita e pede append e particionamento).
- **Lei de Little:** concorrência = vazão × latência. Serve para dimensionar threads, conexões de banco e instâncias: 250 requisições por segundo com 50 ms cada mantêm, em média, 250 × 0,05 ≈ 12 requisições em andamento ao mesmo tempo.
- **Capacidade aproximada:** um serviço Java simples atende algumas centenas a alguns milhares de requisições por segundo por instância; um PostgreSQL bem configurado, milhares de transações simples por segundo; o Kafka, centenas de milhares de mensagens por segundo por cluster pequeno.

```text
Exemplo: notificações para 5 milhões de devedores ativos, 2 notificações por semana cada
  Por dia:       5.000.000 × 2 / 7 ≈ 1,4 milhão de notificações
  Por segundo:   1.400.000 / 100.000 ≈ 14/s em média; picos de 10×  ≈ 140/s
  Banda:         140/s × 2 KB ≈ 280 KB/s no pico (cerca de 2 Mbit/s): irrelevante para um link de 1 Gbps
  Armazenamento: 1,4 milhão × 2 KB × 365 dias ≈ 1 TB por ano de histórico (×3 réplicas ≈ 3 TB, mais os índices)
  Conclusão:     a vazão cabe com folga num banco relacional e em poucos workers;
                 o histórico precisa de particionamento e política de retenção.
```

**E se a estimativa der errada?** Ela vai dar, por um fator de 2 ou 3, e tudo bem. O objetivo é a ordem de grandeza: a diferença entre 15 e 40 requisições por segundo não muda o desenho; a diferença entre 15 e 15.000 muda tudo. Arredonde à vontade (um dia com 100 mil segundos, um registro com 1 KB) e mostre a conta, para que o raciocínio seja fácil de seguir e de corrigir.

**Exercício:** faça as estimativas de vazão (média e pico) e de armazenamento por ano para três sistemas: um encurtador de URL com 100 milhões de acessos por dia; um chat com 1 milhão de usuários ativos; o registro de todos os contatos com devedores de uma empresa de cobrança com 10 milhões de casos ativos.

**Confira** (as suposições entre parênteses são suas; o que vale é a ordem de grandeza):

- Encurtador: 100 milhões/dia ≈ 1.200/s em média e cerca de 10 mil/s no pico. Com leitura:escrita de 100:1 (1 milhão de links novos por dia ≈ 12 escritas/s), 1 milhão × 500 B × 365 ≈ 0,2 TB por ano. É um problema de leitura: cache na frente.
- Chat (40 mensagens por usuário por dia): 40 milhões/dia ≈ 400/s em média e cerca de 4.000/s no pico; 40 milhões × 200 B × 365 ≈ 3 TB por ano. O difícil é manter 1 milhão de conexões abertas, mais que a vazão.
- Contatos de cobrança (2 por caso por mês): 20 milhões/mês ≈ 0,7 milhão/dia ≈ 8/s em média e cerca de 80/s no pico; 240 milhões por ano × 2 KB ≈ 0,5 TB por ano. Cabe num PostgreSQL particionado por mês.

- [ ] Sei os números de latência de referência
- [ ] Sei converter usuários em requisições por segundo, armazenamento e banda
- [ ] Sei usar a Lei de Little para dimensionar a concorrência
- [ ] Sei tirar conclusões de arquitetura a partir das estimativas
- [ ] Uso estimativas como ordem de grandeza, arredondando e mostrando a conta

---

[← 23.1 O método](01-o-metodo.md) · [← Índice](README.md) · [23.3 Blocos de construção →](03-blocos-de-construcao.md)
