# 22.2 Entender antes de mudar

Antes de mexer num sistema legado, invista em entender o que ele faz de verdade:

- **Fluxos de negócio críticos:** quais processos passam por ele e quais não podem parar.
- **Quem usa:** pessoas (quais telas, quais relatórios) e outros sistemas (quais integrações, em que formato, com que frequência).
- **Dados:** o que entra, o que sai, quem mais lê o mesmo banco.
- **Comportamento real em produção:** logs, métricas e consultas ao banco mostram quais funcionalidades são realmente usadas. Muitas vezes uma parte grande do código pode simplesmente ser **removida** em vez de migrada.

Técnicas específicas:

**Testes de caracterização** capturam o comportamento atual, inclusive o que parece errado, para detectar qualquer mudança durante a refatoração ou a migração (tópico 4). Para sistemas grandes, os **testes de aprovação** (golden master) comparam saídas inteiras: rodar milhares de casos reais pelo sistema antigo, guardar as saídas, e garantir que o código refatorado produz exatamente as mesmas. Michael Feathers, em *Working Effectively with Legacy Code*, define legado como código sem testes, e ensina a criar **seams** (costuras): pontos onde dá para trocar um comportamento (uma dependência, a data atual) sem editar o código que está ali, o que permite colocá-lo sob teste antes de mexer nele.

```java
// Golden master em JUnit: a primeira execução gera os arquivos .aprovado.txt a partir do sistema ANTIGO
@ParameterizedTest
@MethodSource("casos")                  // entradas reais anonimizadas, guardadas no repositório
void mantemOComportamentoDoLegado(Path entrada) throws IOException {
    var divida = LeitorDeDivida.ler(Files.readString(entrada));
    var obtido = calculadora.calcularEncargos(divida, DATA_FIXA).toString();   // data fixa, nunca LocalDate.now()
    var aprovado = Path.of(entrada.toString().replace(".entrada.json", ".aprovado.txt"));
    assertEquals(Files.readString(aprovado), obtido);
}
```

Bibliotecas como o ApprovalTests automatizam esse fluxo (guardar, comparar e aprovar a diferença). Depois, qualquer refatoração que altere uma saída quebra o teste, e a diferença mostrada é a pergunta a fazer ao negócio.

**Por que preservar até o que parece errado?** Porque outros sistemas, relatórios ou pessoas podem depender exatamente daquele comportamento ("o arredondamento sempre foi para baixo, e o credor conferia assim"). Durante a migração, o objetivo é mudar a estrutura sem mudar o comportamento; corrigir um comportamento é uma decisão separada, tomada com o negócio, registrada, e feita depois, como uma mudança própria. É a "cerca de Chesterton": não derrube uma cerca sem descobrir por que alguém a construiu.

**Análise de hotspots**, popularizada por Adam Tornhill, cruza **frequência de mudança** (do histórico do Git) com **complexidade**. Arquivos complexos que mudam muito são onde a modernização rende mais; arquivos complexos que ninguém toca podem esperar.

**Por que cruzar as duas coisas?** Complexidade sozinha não é problema se ninguém precisa mexer no código: ele está "pago". Frequência de mudança sozinha também não, se o código é simples. O custo aparece onde os dois se encontram: código difícil de entender que todo mês precisa ser alterado. É ali que a dívida técnica cobra juros (aula 22.9), e é ali que a modernização dá o retorno mais rápido.

```bash
# Arquivos mais alterados no último ano: candidatos a hotspot
git log --since="1 year ago" --name-only --format="" | sort | uniq -c | sort -rn | head -20
# Cruze com o tamanho ou a complexidade (linhas, complexidade ciclomática) de cada um.
# Ferramentas como CodeScene automatizam a análise, incluindo acoplamento temporal
# (arquivos que sempre mudam juntos).
```

**Conversas** com quem mantém o sistema há anos (e com quem o usa) revelam regras, armadilhas e o "porquê" de decisões estranhas. Documente o que aprender.

**Exercício:** rode a análise de hotspots no repositório de um sistema do seu trabalho e identifique os 5 arquivos com maior frequência de mudança e maior tamanho. Escreva testes de caracterização para o mais crítico deles.

- [ ] Sei levantar fluxos, usuários, dados e uso real de um sistema legado
- [ ] Sei escrever testes de caracterização e de aprovação
- [ ] Sei encontrar hotspots com o histórico do Git
- [ ] Sei por que preservar até o comportamento que parece errado durante uma migração

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-11 — Hotspot analysis of the code base](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-11-hotspot-analysis-of-the-code-base.md)

---

[← 22.1 Por que grandes reescritas fracassam](01-por-que-grandes-reescritas-fracassam.md) · [← Índice](README.md) · [22.3 Strangler Fig →](03-strangler-fig.md)
