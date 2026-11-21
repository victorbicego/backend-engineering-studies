# 12.7 Fallbacks e degradação graciosa

Quando uma dependência falha, às vezes é possível entregar algo útil em vez de um erro:

| Fallback | Exemplo |
| --- | --- |
| Último valor conhecido | Mostrar o saldo em cache com "atualizado às 14h02" |
| Valor padrão seguro | Sem a recomendação personalizada, mostrar a oferta padrão de parcelamento |
| Resposta parcial | A tela do devedor sem a seção de histórico de contatos |
| Aceitar e processar depois | Gravar o pedido de acordo e responder 202, processando quando o serviço voltar |
| Funcionalidade desligada | Esconder o botão de pagamento por cartão enquanto o provedor estiver fora |

O fallback é uma **decisão de negócio**, não técnica. Mostrar um limite de crédito desatualizado pode levar a uma decisão errada e ser inaceitável; mostrar um histórico de contatos sem os últimos minutos é perfeitamente aceitável. Combine cada fallback com o product manager e documente.

No nosso domínio, alguns exemplos de decisão: o cálculo do saldo para um acordo nunca deveria usar um valor em cache sem aviso (pode gerar um acordo com o valor errado); a geração de cartas pode esperar (aceitar e processar depois); o envio de SMS pode ser trocado por e-mail se o provedor estiver fora, desde que respeite as regras de contato do devedor. Cada decisão tem consequências regulatórias e de experiência, e precisa de um dono.

Dois cuidados: o fallback precisa ser **mais simples e confiável** que o caminho principal (um fallback que chama outro serviço que também pode falhar só troca um problema por outro); e ele precisa ser **monitorado**. Um fallback silencioso pode esconder uma falha por dias, enquanto os usuários veem dados cada vez mais antigos. Gere métricas e alertas quando os fallbacks forem usados.

**Fallbacks que nunca rodam, não funcionam.** Código que só é executado durante falhas raramente é testado e costuma estar quebrado quando finalmente é necessário. Teste-os de propósito (aula 12.9) e com testes automatizados que forçam a falha (aula 12.8).

**Fail open ou fail closed?** Quando uma verificação falha (o serviço de antifraude está fora), deixar passar (fail open) mantém o negócio funcionando, mas aceita o risco; bloquear (fail closed) é seguro, mas para o negócio. Para segurança e para dinheiro, o padrão é fail closed; para funcionalidades acessórias (recomendações, analytics), fail open.

**Exercício:** para três dependências de um serviço seu, defina com o negócio qual é o comportamento aceitável quando cada uma falha. Implemente os fallbacks com métricas e alertas, e teste derrubando cada dependência.

- [ ] Sei propor fallbacks e validá-los com o negócio
- [ ] Sei por que o fallback precisa ser simples
- [ ] Meus fallbacks geram métricas e alertas
- [ ] Sei decidir entre fail open e fail closed
- [ ] Testo os fallbacks forçando a falha

---

[← 12.6 Rate limiting, load shedding e backpressure](06-rate-limiting-load-shedding-e-backpressure.md) · [← Índice](README.md) · [12.8 Resilience4j na prática →](08-resilience4j-na-pratica.md)
