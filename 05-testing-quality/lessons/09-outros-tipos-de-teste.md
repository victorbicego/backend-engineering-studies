# 5.9 Outros tipos de teste

Os testes baseados em exemplos (as aulas anteriores) têm um limite: eles só verificam os casos que alguém pensou. Esta aula apresenta três tipos complementares, cada um bom para um problema específico.

## Property-based testing (jqwik)

Em vez de escolher exemplos, você declara uma **propriedade** que deve valer para qualquer entrada, e a ferramenta gera milhares de casos (o padrão do jqwik são 1000 tentativas por propriedade, `tries`), incluindo extremos que você não pensaria (zero, valores máximos, listas vazias). Quando encontra uma falha, ela **reduz** o caso até o menor exemplo que ainda falha.

```java
@Property
void soma_das_parcelas_igual_ao_total(
        @ForAll @BigRange(min = "100", max = "100000") @Scale(2) BigDecimal total, // valores com 2 casas, como dinheiro
        @ForAll @IntRange(min = 1, max = 24) int parcelas) {
    var acordo = Acordo.dividir(total, parcelas);
    assertThat(acordo.somaParcelas()).isEqualByComparingTo(total); // a diferença de arredondamento vai para uma parcela
}

@Property
void pagar_antecipado_nunca_custa_mais(@ForAll("dividas") Divida d, @ForAll @IntRange(min = 1, max = 60) int diasAntes) {
    var noPrazo = d.valorParaPagamentoEm(d.vencimento());
    var antecipado = d.valorParaPagamentoEm(d.vencimento().minusDays(diasAntes));
    assertThat(antecipado.valor()).isLessThanOrEqualTo(noPrazo.valor());
}

@Provide
Arbitrary<Divida> dividas() {
    var valores = Arbitraries.bigDecimals().between(new BigDecimal("10"), new BigDecimal("50000")).ofScale(2);
    var vencimentos = Arbitraries.integers().between(0, 365).map(d -> LocalDate.of(2026, 1, 1).plusDays(d));
    return Combinators.combine(valores, vencimentos).as((v, venc) -> umaDivida().comValor(v).vencendoEm(venc).build());
}
```

O `@Provide` define um **gerador** para tipos do seu domínio, combinando geradores menores. O jqwik é um motor próprio da JUnit Platform, e as propriedades aparecem no relatório junto com os outros testes.

**Versão e situação do projeto (leia antes de adotar).** Os exemplos acima usam o jqwik 1.10.2 (a atual em nov/2026) e rodaram com o JUnit 6.1.3, embora o jqwik tenha sido compilado contra a JUnit Platform 1.x. Mas o projeto está em modo de manutenção: o autor avisa que a 1.10.1 será "provavelmente a última" com a Platform 1.x, e que as próximas versões, "se acontecerem", usarão a Platform 6 e Java 21 ou superior (a 1.10.0 foi retirada e não deve ser usada). A partir da 1.10 há ainda uma **cláusula anti-IA** no guia do usuário: o uso do jqwik com agentes de código de IA é fortemente desencorajado, porque a saída dele no console pode confundi-los. Decida isso com o time antes de adotar. As alternativas têm menos recursos: bibliotecas como `junit-quickcheck` e `QuickTheories` (confira se continuam mantidas) ou, sem dependência nova, um `@ParameterizedTest` alimentado por `java.util.Random` com semente fixa (sem a redução automática do caso).

**Como funciona a redução (shrinking)?** Se a propriedade falha com `total = 73.418,27` e `parcelas = 17`, o jqwik tenta valores "menores" (menos dígitos, números mais simples) que ainda falham, até chegar a algo como `total = 100,01` e `parcelas = 3`. Esse é o exemplo que você investiga, muito mais fácil de entender que o original.

**E se falhar só às vezes?** As entradas são aleatórias, mas o jqwik guarda a semente da execução que falhou e a repete na próxima vez, até a falha ser corrigida (isso fica no arquivo `.jqwik-database`; coloque-o no `.gitignore` e não o persista entre execuções do CI). No CI, o que vale é a semente (`seed`) que o jqwik imprime quando a propriedade falha: com ela você reproduz o caso na sua máquina (`@Property(seed = "...")`). Transforme o exemplo reduzido num teste de exemplo comum, para que o caso fique documentado.

Propriedades boas para cálculos financeiros:

- **somas que fecham:** parcelas somam o total, pagamentos alocados somam o valor pago;
- **valores nunca negativos:** saldo, juros, multa;
- **monotonicidade:** mais atraso nunca significa menos juros;
- **ida e volta:** converter e desconverter (serializar e desserializar, câmbio de ida e volta com a mesma taxa) dá o valor original;
- **equivalência com uma implementação simples:** a versão otimizada dá o mesmo resultado que uma versão lenta e obviamente correta.

O difícil no property-based testing é encontrar propriedades; não tente reescrever a regra de negócio dentro do teste (seria a mesma lógica dos dois lados). Propriedades complementam os testes de exemplo, que continuam documentando os casos concretos do negócio.

## Testes de carga (k6, Gatling)

Verificam latência e throughput sob carga realista (tópico 2). Os tipos principais: **carga** (o volume esperado, por um tempo), **estresse** (aumentar até quebrar, para conhecer o limite), **pico** (um salto repentino, como o envio em massa de lembretes) e **resistência** (carga normal por horas, para achar vazamentos de memória e de conexões). Rode num ambiente parecido com produção, com dados em volume realista, antes de lançamentos importantes e periodicamente para detectar regressões de performance. Meça percentis (p95, p99), não a média.

Um script de k6 (JavaScript) que mantém 200 requisições por segundo durante 5 minutos e **falha** se o p95 passar de 300 ms ou se mais de 1% das respostas der erro:

```javascript
import http from 'k6/http';
import { check } from 'k6';

export const options = {
  scenarios: {
    consulta_de_faturas: {
      executor: 'constant-arrival-rate',   // modelo aberto: a taxa de chegada não depende das respostas
      rate: 200, timeUnit: '1s', duration: '5m',
      preAllocatedVUs: 50, maxVUs: 200,
    },
  },
  thresholds: {
    http_req_duration: ['p(95)<300', 'p(99)<800'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const r = http.get(`${__ENV.BASE_URL}/faturas/123`);
  check(r, { 'status 200': (res) => res.status === 200 });
}
```

O ponto sutil é o **modelo de carga**. Um gerador de modelo fechado (N usuários virtuais que esperam a resposta antes de mandar a próxima requisição) faz a carga **cair** justamente quando o servidor trava, e as medições ficam bonitas demais: é o problema conhecido como *coordinated omission*. O executor `constant-arrival-rate` (modelo aberto) mantém a taxa de chegada e mostra a latência real de quem entra na fila. O Gatling faz o mesmo com os perfis de injeção abertos (`constantUsersPerSec`) e permite escrever os cenários em Java. Os critérios (`thresholds`) funcionam como um **SLO de aceite**: o teste vira um portão no pipeline em vez de um relatório que ninguém lê.

Teste de carga não é microbenchmark. Para medir o custo de um trecho de código (um algoritmo, uma serialização), use o JMH (aula 2.7); para medir o serviço inteiro sob tráfego, use k6 ou Gatling.

## Testes de aprovação (snapshot)

Comparam uma saída grande (um JSON, um PDF convertido em texto, uma carta gerada) com uma versão aprovada guardada no repositório. Quando a saída muda, você revisa a diferença e aprova a nova versão.

```java
@Test
void carta_de_cobranca_nao_mudou() {
    var carta = gerador.gerar(umaDivida().comValor("1200.00").vencidaHa(45).build(), HOJE);
    Approvals.verify(carta);   // compara com CartaTest.carta_de_cobranca_nao_mudou.approved.txt
}
```

Com o **ApprovalTests.Java** (`com.approvaltests:approvaltests`, 32.2 em nov/2026), a primeira execução falha e grava um arquivo `.received.txt` ao lado do teste. Você lê o conteúdo e, se estiver correto, renomeia para `.approved.txt` e comita; nas execuções seguintes, qualquer diferença quebra o teste e mostra o que mudou.

São úteis quando escrever asserções campo a campo seria longo demais, e quando a saída precisa ser revisada por uma pessoa (o texto de uma carta de cobrança). O risco é o hábito de aprovar diferenças sem ler: a diferença deve ser pequena e revisada no code review. Remova da saída tudo que varia a cada execução (datas, IDs aleatórios) ou substitua por valores fixos, senão o teste falha sempre.

**Exercício:** escreva três propriedades com jqwik para o cálculo de encargos do seu domínio. Introduza um bug de arredondamento de propósito e veja qual menor exemplo o jqwik encontra. Depois, grave o texto de uma carta de cobrança como teste de aprovação e rode um script k6 simples contra o endpoint de consulta de faturas do projeto.

- [ ] Sei escrever propriedades com jqwik
- [ ] Sei identificar boas propriedades para regras financeiras
- [ ] Sei criar geradores para tipos do domínio e entendo a redução (shrinking)
- [ ] Conheço a situação do jqwik (versão, manutenção, cláusula anti-IA) e as alternativas
- [ ] Sei quando usar testes de carga e de aprovação, e por que o modelo aberto de carga evita a *coordinated omission*

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P1-27 — Property-based tests for money and allocation](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P1-27-property-based-tests-for-money-and-allocation.md)

**Versões verificadas em nov/2026:** Java 25, JUnit 6.1, jqwik 1.10.2 (projeto em modo de manutenção; 1.10.0 retirada), ApprovalTests.Java 32.2, k6 2.4

---

[← 5.8 Testes de arquitetura com ArchUnit](08-testes-de-arquitetura-com-archunit.md) · [← Índice](README.md) · [5.10 TDD →](10-tdd.md)
