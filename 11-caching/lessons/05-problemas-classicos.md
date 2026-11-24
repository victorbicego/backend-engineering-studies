# 11.5 Problemas clássicos

**Cache stampede (thundering herd):** uma chave muito acessada expira, e centenas de requisições simultâneas não a encontram e vão todas à origem ao mesmo tempo, derrubando o banco ou a API. Soluções:

- **Carga única por chave:** só uma requisição recarrega; as outras esperam o resultado. O `LoadingCache` do Caffeine já faz isso dentro de uma instância; entre instâncias, use um lock curto por chave no Redis. Esse lock herda os problemas de qualquer lock com expiração (se o dono demorar mais que o TTL do lock, dois recarregam; aula 10.9), mas aqui o pior caso é só uma recarga duplicada, o que é tolerável.
- **Servir dado velho enquanto recarrega (e em caso de erro):** guarde o valor com um prazo "fresco" e outro, maior, de "ainda utilizável". Passou do fresco, uma requisição recarrega e as outras recebem o valor antigo; se a recarga falha, o valor antigo continua sendo servido por um tempo. É o `stale-while-revalidate` / `stale-if-error` do HTTP (aula 11.9), aplicado dentro da aplicação.
- **Expiração antecipada probabilística:** cada leitura, ao se aproximar da expiração, tem uma pequena chance de recarregar antes, espalhando as recargas no tempo.
- **Refresh-ahead:** renovar em segundo plano antes de expirar (aula 11.2).
- **TTL com variação aleatória (jitter):** evita que muitas chaves gravadas juntas expirem juntas.

Por que isso é tão perigoso? O cache existe justamente porque a origem não aguenta a carga total. Quando uma chave popular expira, a origem recebe, de uma vez, toda a carga que o cache estava absorvendo. Se ela cai, as recargas falham, o cache continua vazio, e o sistema entra num ciclo do qual não sai sozinho.

**Cache avalanche** é o primo maior do stampede: **muitas chaves** deixam de estar no cache ao mesmo tempo, porque foram gravadas juntas com o mesmo TTL (um carregamento em lote às 6h, com TTL de 1 hora) ou porque o nó do cache caiu e reiniciou vazio. O stampede é uma chave quente com muitas requisições; a avalanche é muita coisa fria demais, todas indo à origem juntas. Defesas: jitter no TTL, aquecimento do cache antes de devolver um nó à rotação, alta disponibilidade do cache (réplicas, Sentinel ou Cluster; aula 11.7) e um limite de concorrência nas chamadas à origem (bulkhead, aula 12.5), para que a origem degrade em vez de cair.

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

A corrida é rara, porque a leitura A precisa ser mais lenta que a escrita B inteira. Mas, com milhões de leituras por dia, coisas raras acontecem todos os dias. Mitigações, da mais fraca à mais forte:

- **TTL curto** para dados sensíveis: não evita a corrida, só limita quanto tempo o erro dura.
- **Apagar de novo** alguns segundos após a escrita ("delayed double delete"): é uma **heurística**. Funciona se a leitura A terminar antes do segundo delete, e não dá nenhuma garantia se ela demorar mais.
- **Versão fora da chave apagada** (a forma robusta, mas com estado extra). Cuidado com a ideia ingênua de "gravar o valor com a versão e só aceitar versões maiores": como B **apagou** a chave, não sobrou nenhuma versão para comparar, e o valor velho de A entra sem resistência. A versão precisa viver numa chave separada que o delete não remove. Veja o esquema abaixo.
- **Lease**, o mecanismo descrito no artigo "Scaling Memcache at Facebook": no miss, o cache entrega à leitura A um *token* (o lease); quando B invalida a chave, o token é invalidado junto; quando A tenta gravar com o token antigo, o cache rejeita. O Redis não tem leases nativos, mas o esquema abaixo é, na prática, um lease implementado com Lua.

```text
Chave de versão (sem TTL curto): {credor:42}:ver   Chave do valor: {credor:42}:dado

Leitura A: v = GET {credor:42}:ver   -> 0        (lê a versão ANTES de consultar o banco)
           consulta o banco          -> taxa 2%
Escrita B: atualiza o banco (3%) e confirma (commit)
           INCR {credor:42}:ver      -> 1        (e DEL {credor:42}:dado)
Leitura A: script Lua: "se GET ver == v, então SET dado"
           ver agora é 1, e A leu 0 -> o script recusa a gravação
```

A ordem importa: B só incrementa a versão **depois do commit** (aula 11.3). Se A tivesse lido a versão depois do `INCR`, o banco já teria o valor novo, e a gravação de A seria correta. No Redis Cluster, as duas chaves precisam estar no mesmo slot (por isso a *hash tag* `{credor:42}`; aula 11.7). O custo é uma leitura a mais por miss e uma chave extra por item.

As duas famílias de solução têm um preço: ou são probabilísticas (TTL curto, delayed double delete), ou exigem estado extra e mais código (versão separada, lease). Para a maioria dos dados, TTL curto mais invalidação após o commit basta; reserve a versão para os dados em que um valor velho teimoso causa dano real.

**Exercício:** reproduza o stampede com 500 requisições simultâneas numa chave que acabou de expirar, contando as chamadas à origem. Implemente carga única por chave com lock no Redis e repita. Depois reproduza a inconsistência em escrita concorrente com atrasos artificiais e aplique uma das mitigações (a chave de versão com Lua, por exemplo).

- [ ] Sei distinguir e prevenir stampede, avalanche, penetration e hot keys
- [ ] Sei explicar a corrida que deixa o cache inconsistente
- [ ] Sei as mitigações para essa corrida e por que "versão numa chave apagada" não funciona
- [ ] Sei por que um stampede pode deixar o sistema num ciclo do qual não sai sozinho

---

[← 11.4 Políticas de remoção](04-politicas-de-remocao.md) · [← Índice](README.md) · [11.6 Cache local versus distribuído →](06-cache-local-versus-distribuido.md)
