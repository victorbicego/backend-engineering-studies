# 28.1 A matriz de carreira

A maioria das empresas de tecnologia tem uma **matriz de carreira** (career ladder ou career framework): uma descrição do que se espera em cada nível, organizada em dimensões como:

| Dimensão | Pleno | Sênior | Staff |
| --- | --- | --- | --- |
| Escopo técnico | Tarefas e features | Um serviço ou uma área do time | Vários times ou um domínio |
| Autonomia | Com orientação em problemas novos | Resolve problemas ambíguos sozinho | Define quais problemas resolver |
| Qualidade e design | Código correto e testado | Designs robustos; antecipa falhas | Direção técnica e padrões para vários times |
| Influência | No próprio trabalho | No time | Na organização |
| Mentoria | Ajuda colegas pontualmente | Mentora pessoas do time | Desenvolve líderes técnicos |
| Comunicação | Clara no time | Documentos e discussões com outros times | Alinha times e liderança |

(Os textos variam muito entre empresas; a tabela é só uma ilustração do formato.)

Duas distinções que a tabela não mostra. Primeiro, **trilha técnica (IC, *individual contributor*) × trilha de gestão (EM, *engineering manager*)**: a partir de sênior, as carreiras se separam: uma segue aprofundando escopo técnico e influência, a outra passa a ser medida por resultados do time e pelo desenvolvimento das pessoas. Escolha pelo tipo de trabalho que você quer fazer no dia a dia, não pelo título. Segundo, **tech lead é um papel, não um nível**: alguém sênior ou staff conduz tecnicamente um time por um período. Já o nível staff costuma ter "arquétipos" (por exemplo, quem lidera tecnicamente um time, quem resolve os problemas mais difíceis, quem desenha a arquitetura de um domínio, quem faz a ponte com a diretoria), e a matriz da sua empresa diz quais ela reconhece. O papel de arquiteto, como nível ou como título, varia ainda mais entre empresas.

É o documento mais importante para a sua promoção, porque define as regras do jogo. Se a sua empresa tem uma, peça ao seu gestor e estude em detalhe, incluindo os exemplos e a forma como ela é usada nas avaliações. Se não tem, use matrizes públicas como referência (várias empresas publicam as suas em handbooks de engenharia abertos; busque por "engineering career ladder" mais o nome da empresa e confira se o link ainda existe) e combine com o gestor quais critérios valem para você.

**E se a matriz for vaga demais?** Muitas são ("demonstra impacto em nível de área"). Peça ao gestor exemplos concretos de pessoas promovidas recentemente e do que elas fizeram, e transforme cada critério vago em algo observável junto com ele ("para nós, impacto em nível de área significa conduzir uma decisão que mudou como pelo menos dois times trabalham"). Combinar a interpretação antes evita a surpresa de ouvir, no ciclo de promoção, que as suas evidências "não eram bem isso".

Para cada critério do próximo nível, faça um **mapa de evidências**: o que você já tem (com exemplos concretos e links) e o que falta (a lacuna, e como preenchê-la).

```text
Critério (sênior): "Conduz o design de soluções para problemas ambíguos do time"
  Evidências:  design doc da migração para Outbox (link), aprovado pelo time e por plataforma;
               conduzi a RFC de idempotência (link) até a decisão
  Lacuna:      nenhum design que envolveu outro time como dono de uma parte
  Plano:       assumir o design da integração com o novo provedor de SMS (envolve o time de notificações)
```

**Exercício:** obtenha a matriz de carreira da sua empresa (ou escolha uma pública com o seu gestor) e faça o mapa de evidências completo para o próximo nível, com evidências, lacunas e um plano para cada critério.

- [ ] Tenho a matriz de carreira da minha empresa ou uma referência combinada
- [ ] Mapeei minhas evidências e lacunas para o próximo nível
- [ ] Sei a diferença entre trilha técnica e de gestão, e entre tech lead (papel) e staff (nível)
- [ ] Sei transformar critérios vagos da matriz em evidências observáveis com o gestor

---

[← Índice](README.md) · [28.2 Promoção é reconhecimento →](02-promocao-e-reconhecimento.md)
