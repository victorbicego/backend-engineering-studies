# 11.5 Problemas clássicos

**Cache stampede (thundering herd):** uma chave muito acessada expira, e centenas de requisições simultâneas não a encontram e vão todas à origem ao mesmo tempo, derrubando o banco ou a API. Soluções:

- **Carga única por chave:** só uma requisição recarrega; as outras esperam o resultado. O `LoadingCache` do Caffeine já faz isso dentro de uma instância; entre instâncias, use um lock curto por chave no Redis.
- **Expiração antecipada probabilística:** cada leitura, ao se aproximar da expiração, tem uma pequena chance de recarregar antes, espalhando as recargas no tempo.
- **Refresh-ahead:** renovar em segundo plano antes de expirar (aula 11.2).
- **TTL com variação aleatória (jitter):** evita que muitas chaves gravadas juntas expirem juntas.

Por que isso é tão perigoso? O cache existe justamente porque a origem não aguenta a carga total. Quando uma chave popular expira, a origem recebe, de uma vez, toda a carga que o cache estava absorvendo. Se ela cai, as recargas falham, o cache continua vazio, e o sistema entra num ciclo do qual não sai sozinho.

**Cache penetration:** consultas a chaves que **não existem** passam sempre pelo cache (nada é gravado) e batem na origem toda vez, às vezes num ataque deliberado. Soluções: cachear também a ausência, com TTL curto; ou um filtro de Bloom com as chaves existentes.

Ao cachear a ausência, use um TTL curto e invalide quando o item for criado; senão, um credor recém-cadastrado continua "não existindo" até o TTL expirar. O filtro de Bloom responde "com certeza não existe" ou "talvez exista", com pouca memória; ele precisa ser atualizado quando itens são criados, e não suporta remoções sem variantes especiais. Para ataques deliberados, combine com rate limiting (aula 12.6).

**Hot key:** uma única chave recebe tráfego demais para o nó do Redis que a guarda. Soluções: um cache local na frente (aula 11.6); ou replicar a chave com sufixos (`credor:42#1` a `#8`) e ler de um deles aleatoriamente.

**Inconsistência em escrita concorrente**, a mais sutil:

```text
1. Leitura A: cache vazio; busca no banco -> taxa = 2%
2. Escrita B: atualiza o banco para 3% e apaga a chave do cache
3. Leitura A: grava no cache o valor que leu antes: 2%
Resultado: o cache fica com 2% (errado) até o TTL expirar.
```

Mitigações: TTL curto para dados sensíveis; apagar a chave de novo alguns segundos após a escrita ("delayed double delete"); ou gravar no cache com versão e só aceitar versões maiores que a atual.

A corrida é rara, porque a leitura A precisa ser mais lenta que a escrita B inteira. Mas, com milhões de leituras por dia, coisas raras acontecem todos os dias. A versão no cache é a solução mais robusta: o valor gravado carrega a versão da linha (o `@Version`, aula 7.5), e um script Lua (aula 11.7) só grava se a versão for maior que a já presente. Com isso, um valor antigo nunca sobrescreve um mais novo.

**Exercício:** reproduza o stampede com 500 requisições simultâneas numa chave que acabou de expirar, contando as chamadas à origem. Implemente carga única por chave com lock no Redis e repita. Depois reproduza a inconsistência em escrita concorrente com atrasos artificiais e aplique uma das mitigações.

- [ ] Sei prevenir stampede, penetration e hot keys
- [ ] Sei explicar a corrida que deixa o cache inconsistente
- [ ] Sei as mitigações para essa corrida
- [ ] Sei por que um stampede pode deixar o sistema num ciclo do qual não sai sozinho

---

[← 11.4 Políticas de remoção](04-politicas-de-remocao.md) · [← Índice](README.md) · [11.6 Cache local versus distribuído →](06-cache-local-versus-distribuido.md)
