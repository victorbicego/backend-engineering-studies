# 22.5 Branch by abstraction

O Strangler Fig funciona na **borda** do sistema, interceptando requisições. Para trocar algo **dentro** do sistema (uma biblioteca de cálculo, um componente de geração de PDF, o acesso a um banco, um cliente de um parceiro) sem um ramo longo no Git, usa-se o **branch by abstraction**:

1. Crie uma **abstração** (uma interface) na frente do componente antigo.
2. Faça **todo o código** usar a abstração, em vez do componente diretamente.
3. Crie a **nova implementação** atrás da mesma abstração.
4. **Alterne** entre as duas com uma feature flag, aos poucos (primeiro em testes, depois para uma parte do tráfego, depois para tudo).
5. **Remova**, nesta ordem, a flag, a implementação antiga e, se não for mais útil, a abstração.

```java
// Passo 1 e 2: abstração usada por todo o código
public interface GeradorCarta { byte[] gerar(Carta carta); }

// Implementação antiga, sem mudanças internas
@Component("geradorLegado") class GeradorCartaJasper implements GeradorCarta { ... }

// Passo 3: implementação nova
@Component("geradorNovo")   class GeradorCartaHtmlPdf implements GeradorCarta { ... }

// Passo 4: escolha por feature flag
@Primary @Component
class GeradorCartaRoteado implements GeradorCarta {
    // construtor recebe os dois geradores e um cliente de flags (por exemplo, o Client do OpenFeature)
    public byte[] gerar(Carta carta) {
        return flags.getBooleanValue("gerador-carta-novo", false, contexto(carta))
            ? novo.gerar(carta)
            : legado.gerar(carta);
    }
}
```

Todo o trabalho acontece no **ramo principal**, em pull requests pequenos, com o sistema sempre funcionando e sempre implantável (tópico 18). Combinado com a execução paralela (aula 22.7), dá para comparar as duas implementações em produção antes de trocar.

**Feature flags de migração têm prazo de validade.** Elas são *release toggles* (Pete Hodgson, no artigo *Feature Toggles* do site de Martin Fowler): devem ser curtas e removidas assim que a troca termina, senão o código fica cheio de caminhos mortos e ninguém sabe mais qual é o "de verdade". O **OpenFeature** é uma especificação aberta de API para flags (o `getBooleanValue(chave, padrão, contexto)` do código acima é dele), que permite trocar a ferramenta de flags sem mexer no código. Remova na ordem certa: primeiro a flag (com 100% no novo), depois a implementação antiga, e por último a abstração, se ela não tiver mais utilidade. Dê a cada flag de migração uma data de remoção e um responsável.

**Por que não um branch longo no Git?** Porque, durante semanas de trabalho num branch, o ramo principal continua mudando, e a integração no final vira exatamente o problema que a integração contínua evita (aula 18.1). Com a abstração, as duas implementações convivem no mesmo código, a troca é uma configuração, e cada pequeno passo já está em produção, testado.

**Strangler Fig ou branch by abstraction?** O primeiro troca o sistema por fora (desviando requisições entre sistemas diferentes); o segundo troca um componente por dentro (dentro do mesmo código). Numa migração grande, os dois aparecem juntos: a aula 22.8 usa branch by abstraction para trocar um módulo interno por um cliente de um serviço novo.

**Exercício:** troque, com branch by abstraction, uma dependência interna do projeto integrador (por exemplo, a geração de PDFs de cartas ou o cliente de envio de e-mails), alternando por feature flag, com um pull request por passo.

- [ ] Sei os cinco passos do branch by abstraction
- [ ] Sei a diferença de uso entre Strangler Fig e branch by abstraction
- [ ] Sei por que a abstração substitui um branch longo
- [ ] Sei que toda flag de migração precisa de data de remoção, e a ordem de remoção (flag, implementação antiga, abstração)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-15 — Replace the email provider with branch by abstraction](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-15-replace-the-email-provider-with-branch-by-abstraction.md)

**Versões verificadas em nov/2026:** OpenFeature Java SDK 1.23

---

[← 22.4 Anti-corruption layer](04-anti-corruption-layer.md) · [← Índice](README.md) · [22.6 Migração de dados →](06-migracao-de-dados.md)
