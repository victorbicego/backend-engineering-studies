# 18.5 Deploy versus release e feature flags

**Deploy** é colocar o código em produção. **Release** é ligar a funcionalidade para os usuários. Separar os dois reduz drasticamente o risco: o código vai para produção desligado; a funcionalidade é ativada aos poucos (time interno, depois 5% dos usuários, depois um credor piloto, depois todos), observando as métricas; e, se algo der errado, ela é desligada em segundos, sem novo deploy e sem rollback.

```java
// OpenFeature: API padrão, independente do provedor de flags
@Service
class AcordoService {
    private final Client flags = OpenFeatureAPI.getInstance().getClient();

    Acordo propor(PropostaAcordo p) {
        var contexto = new ImmutableContext(p.devedorId(), Map.of("credor", new Value(p.credorId())));
        if (flags.getBooleanValue("novo-calculo-parcelas", false, contexto)) {
            return calculoNovo.propor(p);
        }
        return calculoAtual.propor(p);
    }
}
```

Tipos de flag, com ciclos de vida diferentes:

| Tipo | Uso | Duração |
| --- | --- | --- |
| Release | Entrega gradual de uma funcionalidade | Dias ou semanas; depois **removida** |
| Experimento | Testes A/B | Até o fim do experimento |
| Operacional (kill switch) | Desligar uma funcionalidade pesada ou uma integração durante um incidente | Permanente |
| Permissão | Funcionalidades por cliente ou plano | Permanente |

Ferramentas: **Unleash** (open source), **LaunchDarkly**, **Flagsmith**, **Flipt**, todas compatíveis com o **OpenFeature**, que evita depender de um fornecedor específico.

**Onde avaliar a flag?** Uma vez, na entrada do caso de uso, e não espalhada em vinte `if`s pelo código. Ainda melhor: as duas implementações atrás de uma interface (como no exemplo, `calculoNovo` e `calculoAtual`), e a flag só escolhe qual usar. Remover a flag depois vira apagar uma classe e uma linha.

**E se o serviço de flags cair?** O SDK guarda as últimas regras em memória e as usa enquanto o servidor está fora, e o valor padrão (o `false` do exemplo) é usado quando não há nenhuma regra. Escolha o padrão como o comportamento seguro: normalmente, o caminho antigo.

**Consistência por usuário:** para uma liberação de 25%, o mesmo devedor deve ver sempre a mesma versão. As ferramentas fazem isso calculando um hash do identificador do contexto (o `devedorId` no exemplo), em vez de sortear a cada requisição.

Flags de release são **dívida técnica com prazo**: cada flag dobra os caminhos possíveis do código e precisa ser testada nos dois estados. Ao criar uma flag, crie também a tarefa para removê-la. Centenas de flags antigas tornam o código impossível de entender.

**Exercício:** implemente o novo cálculo de parcelas atrás de uma flag com o OpenFeature e o Unleash. Libere primeiro para um credor piloto, depois para 25% e para 100%, comparando métricas entre os grupos. Por fim, remova a flag e o código antigo.

- [ ] Sei separar deploy de release
- [ ] Conheço os tipos de feature flag e seus ciclos de vida
- [ ] Removo flags de release após a entrega
- [ ] Avalio a flag num único ponto e escolho um padrão seguro

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P3-31 — Feature flags with OpenFeature](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P3-31-feature-flags-with-openfeature.md)

---

[← 18.4 Qualidade no pipeline](04-qualidade-no-pipeline.md) · [← Índice](README.md) · [18.6 Estratégias de deploy →](06-estrategias-de-deploy.md)
