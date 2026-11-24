# 18.5 Deploy versus release e feature flags

**Deploy** é colocar o código em produção. **Release** é ligar a funcionalidade para os usuários. Separar os dois reduz drasticamente o risco: o código vai para produção desligado; a funcionalidade é ativada aos poucos (time interno, depois 5% dos usuários, depois um credor piloto, depois todos), observando as métricas; e, se algo der errado, ela é desligada em segundos, sem novo deploy e sem rollback.

```java
// Uma vez, na inicialização (ex.: numa classe @Configuration). Sem provedor registrado, o
// OpenFeature usa um provedor "vazio" e getBooleanValue devolve sempre o padrão (false), sem avisar
OpenFeatureAPI.getInstance().setProvider(provedorDeFlags);   // Unleash, flagd, LaunchDarkly...

// OpenFeature: API padrão, independente do provedor de flags
@Service
class AcordoService {
    private final Client flags = OpenFeatureAPI.getInstance().getClient();

    Acordo propor(PropostaAcordo p) {
        // chave de segmentação pseudonimizada: o provedor não recebe o ID real do devedor
        var contexto = new ImmutableContext(pseudonimo(p.devedorId()), Map.of("credor", new Value(p.credorId())));
        if (flags.getBooleanValue("novo-calculo-parcelas", false, contexto)) {
            return calculoNovo.propor(p);
        }
        return calculoAtual.propor(p);
    }
}
```

**Cuidado com o que vai no contexto de avaliação.** O contexto é enviado ao provedor; com um serviço SaaS, mandar o identificador de uma pessoa é transferência de dado pessoal (aula 19.10). Use um identificador pseudonimizado (por exemplo, um HMAC do ID com segredo seu, que continua estável e por isso mantém a consistência por usuário) ou avalie localmente, com um provedor que roda dentro da sua infraestrutura (flagd, Unleash self-hosted). Pseudonimizado ainda é dado pessoal para a lei, mas reduz muito a exposição. Prefira atributos que não identificam pessoas, como o `credor`.

Tipos de flag, com ciclos de vida diferentes:

| Tipo | Uso | Duração |
| --- | --- | --- |
| Release | Entrega gradual de uma funcionalidade | Dias ou semanas; depois **removida** |
| Experimento | Testes A/B | Até o fim do experimento |
| Operacional (kill switch) | Desligar uma funcionalidade pesada ou uma integração durante um incidente | Permanente |
| Permissão | Funcionalidades por cliente ou plano | Permanente |

Ferramentas: **Unleash** (open source), **LaunchDarkly**, **Flagsmith**, **Flipt**, todas compatíveis com o **OpenFeature**, que evita depender de um fornecedor específico.

**Onde avaliar a flag?** Uma vez, na entrada do caso de uso, e não espalhada em vinte `if`s pelo código. Ainda melhor: as duas implementações atrás de uma interface (como no exemplo, `calculoNovo` e `calculoAtual`), e a flag só escolhe qual usar. Remover a flag depois vira apagar uma classe e uma linha.

**E se o serviço de flags cair?** O comportamento depende do **provedor**, não do OpenFeature: muitos SDKs (Unleash, LaunchDarkly) guardam as últimas regras em memória e as usam enquanto o servidor está fora, mas confirme isso na documentação do seu provedor. Quando não há nenhuma regra disponível, vale o valor padrão (o `false` do exemplo). Escolha o padrão como o comportamento seguro: normalmente, o caminho antigo.

**Consistência por usuário:** para uma liberação de 25%, o mesmo devedor deve ver sempre a mesma versão. As ferramentas fazem isso calculando um hash da chave de segmentação do contexto (o `pseudonimo(devedorId)` no exemplo), em vez de sortear a cada requisição.

Flags de release são **dívida técnica com prazo**: cada flag dobra os caminhos possíveis do código e precisa ser testada nos dois estados. Ao criar uma flag, crie também a tarefa para removê-la. Centenas de flags antigas tornam o código impossível de entender.

**Exercício:** implemente o novo cálculo de parcelas atrás de uma flag com o OpenFeature e o Unleash. Libere primeiro para um credor piloto, depois para 25% e para 100%, comparando métricas entre os grupos. Por fim, remova a flag e o código antigo.

- [ ] Sei separar deploy de release
- [ ] Conheço os tipos de feature flag e seus ciclos de vida
- [ ] Removo flags de release após a entrega
- [ ] Avalio a flag num único ponto e escolho um padrão seguro

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-31 — Feature flags with OpenFeature](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-31-feature-flags-with-openfeature.md)

**Versões verificadas em nov/2026:** OpenFeature Java SDK 1.23, Java 25.

---

[← 18.4 Qualidade no pipeline](04-qualidade-no-pipeline.md) · [← Índice](README.md) · [18.6 Estratégias de deploy →](06-estrategias-de-deploy.md)
