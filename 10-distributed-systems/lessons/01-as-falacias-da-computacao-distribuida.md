# 10.1 As falácias da computação distribuída

As "oito falácias da computação distribuída" são suposições falsas que quase todo desenvolvedor faz, sem perceber, ao escrever código que conversa pela rede. As sete primeiras foram listadas por Peter Deutsch, na Sun Microsystems, em 1994; a oitava (a rede é homogênea) foi acrescentada por James Gosling por volta de 1997. Cada uma gera um tipo conhecido de bug:

| Falácia | Bug típico |
| --- | --- |
| A rede é confiável | Código sem timeout nem retry; operações que ficam pela metade |
| A latência é zero | Laços que fazem uma chamada remota por item: 100 itens × 20 ms = 2 segundos |
| A banda é infinita | Endpoints que devolvem listas enormes; eventos com payloads gigantes |
| A rede é segura | Tráfego interno sem TLS e sem autenticação entre serviços |
| A topologia não muda | IPs fixos em configuração, que quebram quando um pod é recriado |
| Existe um único administrador | Supor que você controla todos os sistemas, firewalls e versões |
| O custo de transporte é zero | Ignorar o custo de transferência de dados entre zonas e regiões na nuvem |
| A rede é homogênea | Supor que todos os clientes e serviços usam o mesmo protocolo, formato e versão |

```java
// "A latência é zero": N chamadas remotas em sequência
for (var id : idsDeDividas) {
    var devedor = clienteApi.buscar(id);       // 20 ms cada; 500 dívidas = 10 s
    ...
}
// Melhor: uma chamada em lote
var devedores = clienteApi.buscarVarios(idsDeDividas);   // uma ida e volta
```

## Por que elas são tão fáceis de esquecer

Frameworks fazem uma chamada remota parecer uma chamada de método comum: `clienteApi.buscar(id)` tem a mesma cara de `repositorio.buscar(id)`. Mas uma chamada local leva nanossegundos e nunca "talvez tenha acontecido"; uma remota leva milissegundos e pode falhar de formas ambíguas (aula 10.2). Esconder essa diferença é cômodo no código e perigoso em produção. Por isso, em código de domínio, deixe explícito que uma operação é remota (no nome, no tipo de retorno, numa porta separada, aula 20.4).

Além disso, em desenvolvimento local tudo está na mesma máquina: latência zero, rede perfeita, um único administrador. As falácias só aparecem em produção, sob carga e com falhas reais.

## Na nuvem, hoje

Algumas falácias ganharam formas novas:

- **O custo de transporte:** tráfego entre zonas de disponibilidade e entre regiões é cobrado. Um serviço que replica eventos grandes entre zonas pode gerar uma conta relevante (tópico 15).
- **A topologia não muda:** no Kubernetes, pods são recriados a todo momento com IPs novos. Use nomes de serviço (DNS) e cuidado com caches de DNS longos na JVM.
- **A rede é segura:** "está na rede interna" não é proteção. Autentique serviços entre si (aula 8.9, tópico 19).
- **A rede é homogênea:** clientes com versões diferentes da sua API e do seu formato de eventos convivem por meses (aulas 8.6 e 9.8).

Quase todo sistema distribuído robusto nasce de levar essas falácias a sério desde o design.

**Exercício:** revise um serviço do seu trabalho procurando uma ocorrência concreta de cada falácia. Para as três mais graves, descreva o bug que ela pode causar e a correção.

- [ ] Sei citar as oito falácias e um bug causado por cada
- [ ] Sei por que chamadas remotas não devem parecer chamadas locais no código de domínio

---

[← Índice](README.md) · [10.2 Modelos de falha →](02-modelos-de-falha.md)
