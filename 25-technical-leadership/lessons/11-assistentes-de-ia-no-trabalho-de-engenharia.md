# 25.11 Assistentes de IA no trabalho de engenharia

*Esta aula trata do papel do líder: as práticas que o time combina e os riscos que ele precisa gerenciar. As técnicas detalhadas de uso (instruções, configuração do projeto, trabalho com agentes) estão nas aulas 30.1 a 30.4, e a construção de funcionalidades com IA no restante do tópico 30.*

Assistentes de código baseados em IA já fazem parte do dia a dia da maioria dos times, e empresas perguntam em entrevistas como você os usa. Para um sênior ou staff, a questão não é só usar bem, mas ajudar o time a usar com qualidade e segurança.

Onde eles costumam render mais:

- **Código repetitivo:** DTOs, mapeamentos, testes parametrizados, configurações, scripts.
- **Explorar código desconhecido:** "explique o que este módulo faz", "onde este valor é calculado?".
- **Primeiros rascunhos** de testes, de documentação, de ADRs e de mensagens.
- **Tarefas mecânicas grandes:** migrações de API, renomeações, atualização de dependências, junto com ferramentas como o OpenRewrite.
- **Aprender:** pedir explicações e exemplos de um conceito novo, e depois conferir na documentação oficial.

Os riscos, e como lidar com eles:

- **Código plausível e errado:** o assistente pode inventar métodos que não existem, usar APIs desatualizadas ou introduzir bugs sutis de concorrência, segurança e transações. Você continua **responsável** por cada linha: revise como revisaria o código de um colega, e exija testes.
- **Testes que confirmam o erro:** testes gerados a partir do próprio código testam o que ele **faz**, não o que **deveria** fazer. Escreva (ou revise com muito cuidado) os testes das regras de negócio a partir dos requisitos.
- **Dados sensíveis:** nunca cole dados pessoais de devedores, segredos ou código proprietário em ferramentas não aprovadas pela empresa. Siga a política de uso de IA da empresa; na Alemanha, a área de proteção de dados e, em muitos casos, o Betriebsrat participam dessas decisões.
- **Perda de aprendizado:** aceitar soluções sem entendê-las reduz o crescimento, principalmente de pessoas em início de carreira. Ao estudar este plano, escreva o código você mesmo primeiro (é o passo 2 de "Como estudar cada tópico", no [plano de estudos](../../docs/plan/README.md)) e use a IA para revisar e comparar depois. Para o time, há um efeito de longo prazo: se as tarefas simples, que formavam os júniores, passam todas para a IA, de onde vêm os sêniores daqui a cinco anos? Reserve trabalho de aprendizado para quem está começando, com revisão e mentoria.
- **Cadeia de suprimentos:** assistentes às vezes sugerem dependências que **não existem**. Atacantes já registram pacotes com esses nomes "alucinados" para que alguém os instale (*slopsquatting*). Confira cada dependência nova sugerida, como na aula 19.8.
- **Agentes com permissões:** um agente que executa comandos, abre pull requests ou acessa ferramentas por MCP pode ser manipulado por instruções escondidas num arquivo, numa issue ou numa página que ele leu (injeção de prompt, aula 30.10). Dê a ele o mínimo de permissões, nunca credenciais de produção, e revise as ações com efeito antes de executá-las.
- **Licença e propriedade:** o código gerado pode reproduzir trechos de código com licença incompatível. Use ferramentas aprovadas pela empresa (que costumam oferecer filtros e garantias contratuais) e mantenha a análise de licenças no pipeline.

Para o time, um sênior pode propor **práticas combinadas**: quais ferramentas são aprovadas; o que nunca enviar a elas; que código gerado passa pelo mesmo review e pelas mesmas exigências de teste; e como compartilhar boas instruções (por exemplo, um arquivo no repositório com as convenções do projeto, que os assistentes leem como contexto).

**Como medir se está ajudando?** Não pela quantidade de código gerado, mas pelos mesmos indicadores de sempre: lead time, taxa de falha de mudanças, bugs encontrados em produção, tempo de revisão (aula 18.9). Se o time entrega mais rápido, mas os pull requests ficam maiores, as revisões mais superficiais e os incidentes aumentam, o ganho é aparente. Acompanhe os dois lados.

Por que medir, e não confiar na impressão? Porque a impressão engana. Num estudo controlado do METR, publicado em 2025, desenvolvedores experientes de projetos open source levaram cerca de **19% mais tempo** para concluir tarefas reais com assistentes de IA do que sem eles, embora **acreditassem** ter sido mais rápidos. O resultado depende muito do tipo de tarefa e da familiaridade com o código, e outras pesquisas (como o relatório do DORA de 2025 sobre desenvolvimento assistido por IA) mostram ganhos em alguns contextos e riscos para a estabilidade em outros. A lição para um líder é a mesma: defina antes o que seria uma melhoria, e meça.

```text
Instrução fraca:  "Crie um endpoint para acordos."

Instrução melhor: "No módulo acordos (arquitetura hexagonal, ver docs/arquitetura.md), crie o caso de
                  uso ProporAcordo seguindo o padrão de RegistrarPagamento. Regras: máximo de 24
                  parcelas; valor mínimo de parcela de 25 euros; resultado como sealed interface
                  ResultadoAcordo. Não use Lombok. Escreva os testes unitários do caso de uso com
                  fakes das portas, cobrindo cada regra. Não altere outros módulos."
```

**Exercício:** escolha uma tarefa real e faça-a duas vezes: uma escrevendo você mesmo, e outra com um assistente de IA aprovado pela empresa, usando uma instrução detalhada como a do exemplo. Compare tempo, qualidade, bugs encontrados na revisão e o quanto você aprendeu. Depois escreva uma proposta de uma página com as práticas de uso de IA para o seu time.

- [ ] Sei onde assistentes de IA rendem mais e onde exigem mais cuidado
- [ ] Reviso código gerado com o mesmo rigor de um código de colega
- [ ] Conheço e sigo a política de uso de IA e de proteção de dados da empresa
- [ ] Avalio o efeito da IA pelas métricas de entrega e qualidade, não pelo volume de código, e sei por que a impressão de ganho engana
- [ ] Conheço os riscos de dependências alucinadas, de agentes com permissões e o efeito sobre a formação de júniores

---

[← 25.10 Cultura de engenharia na Alemanha](10-cultura-de-engenharia-na-alemanha.md) · [← Índice](README.md) · [25.12 Estimativa e execução de projetos →](12-estimativa-e-execucao-de-projetos.md)
