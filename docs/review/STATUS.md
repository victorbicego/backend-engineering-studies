# Estado das correções da revisão

Atualizado em 24/11/2026. Base: [REVIEW.md](REVIEW.md) (687 achados).

## Feito

- **Achados das aulas:** os achados da seção 3 foram aplicados nos 32 tópicos, incluindo os 37 de gravidade alta. As decisões tomadas antes das correções:
  - **D1, tickets:** os links das aulas foram mantidos como estão. Os 192 arquivos de `docs/tickets/` existem no `debt-collection-platform`, mas ainda precisam ser enviados ao GitHub (push pendente).
  - **D2, versões:** as aulas sensíveis a versão terminam com uma linha "**Versões verificadas em nov/2026:** ...".
  - **D3, READMEs dos tópicos:** tabela de aulas preenchida e promessas de módulo Maven corrigidas.
  - **D5, código:** o módulo `01-modern-java` ganhou exemplos e testes para os trechos de maior risco (`InvoiceStatus`, `Pecs`, `Result`, `Money` corrigido). O módulo de snippets dos tópicos 1 a 4 **ainda não foi criado**.
  - **D6, plano:** `docs/plan/` alinhado aos números reais.
- **Lacunas:** as mais importantes foram resolvidas ampliando aulas existentes; as dez que sobraram estão em [LACUNAS.md](LACUNAS.md), para decidir.

## Pendente

`./mvnw verify` passou no Mac em 24/11/2026 (Java 25): 29 testes, nenhuma falha.

1. **Push do `debt-collection-platform`** (backlog e 192 tickets), para os links "Tickets do projeto" funcionarem.
2. **Escolher as lacunas** de [LACUNAS.md](LACUNAS.md) que viram aula nova.
3. **Módulo de snippets** dos tópicos 1 a 4 (decisão D5), se ainda fizer sentido.
4. **Parte 2: roteiros de podcast** das 320 aulas restantes, começando pelas aulas 1.3 a 1.9, no formato dos dois roteiros existentes.

## Observações

- As linhas de versão citam Spring Boot 4.0, 4.1 ou 4.2, conforme a aula foi revisada; vale padronizar quando a versão em uso no projeto estiver definida.
- Afirmações jurídicas (BGB, GDPR, LGPD, AI Act, BetrVG, ArbZG) foram escritas com cuidado e com a ressalva de validar com o jurídico; elas não substituem essa validação.
