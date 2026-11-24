# 30.4 Trabalhar com agentes de código

Agentes de código não só sugerem trechos: leem o repositório, editam vários arquivos, rodam comandos e testes, e iteram até concluir uma tarefa. Usados com método, aceleram muito tarefas bem definidas; sem método, produzem mudanças grandes, difíceis de revisar e com bugs sutis.

Um fluxo que funciona:

1. **Tarefa pequena e bem delimitada**, com critério de pronto claro ("os testes X e Y passam", "o endpoint devolve 422 neste caso").
2. **Plano primeiro:** peça o plano, revise e corrija antes de deixar o agente implementar.
3. **Testes como verificação:** peça que escreva ou rode os testes e só considere a tarefa pronta com eles verdes. Para regras de negócio, escreva (ou revise com muito cuidado) os testes a partir dos requisitos, não do código gerado (aula 25.11).
4. **Revisão do diff completo**, como o pull request de um colega: lógica, concorrência, transações, segurança, nomes, código desnecessário. Peça explicações do que não entender.
5. **Commits pequenos**, um por passo, para poder voltar atrás.

Onde costumam render mais (experiência comum, a confirmar nas suas medições): migrações mecânicas (de `RestTemplate` para `RestClient`, de `javax` para `jakarta`), testes para código existente, atualização de dependências, scripts e ferramentas internas, protótipos, investigação de código desconhecido. Onde exigem mais cuidado: regras de negócio sutis, concorrência, segurança, mudanças de dados em produção.

**Segurança ao usar agentes:** rode-os em ambientes isolados (um container ou uma máquina de desenvolvimento), nunca com credenciais de produção; revise os comandos que exigem permissão; e lembre que conteúdo lido pelo agente (um README de uma dependência, uma página web, um ticket) pode conter instruções maliciosas (prompt injection, aula 30.10).

```text
Tarefa bem definida para um agente:
"No módulo pagamentos, migre todos os usos de RestTemplate para RestClient.
Critério de pronto: ./mvnw verify passa; nenhuma referência a RestTemplate restante;
timeouts mantidos com os mesmos valores (ver PagamentosConfig).
Passo 1: liste os arquivos afetados e o plano, e espere a minha aprovação.
Passo 2: migre um arquivo por commit."
```

**Por que o plano primeiro?** Porque corrigir um plano custa uma mensagem; corrigir 20 arquivos editados na direção errada custa a revisão de todos eles. O plano também revela cedo se o agente entendeu a tarefa e as convenções. Para tarefas que você mesmo não sabe planejar, o problema não é o agente: a tarefa ainda não está entendida (aula 25.12).

**Quem é responsável pelo código do agente?** Você, exatamente como pelo seu próprio código. "O agente escreveu" não é uma explicação aceitável num postmortem, e o revisor do pull request deve aplicar o mesmo padrão que aplica a qualquer outra mudança.

**Como saber se ajudou?** Não confie na sensação de velocidade: estudos com desenvolvedores experientes em bases de código conhecidas mostram resultados mistos, e o tempo de revisão e de correção conta. Meça nas suas tarefas (tempo total, incluindo revisão, e defeitos encontrados depois) e compare com fazer sem o agente. Respeite também a política da empresa: use apenas ferramentas aprovadas, com o contrato de dados e as regras de licença e de propriedade intelectual que o jurídico definiu para o código enviado e o gerado.

**Exercício:** escolha uma tarefa mecânica real do seu trabalho ou do projeto integrador e execute-a com um agente aprovado pela empresa, seguindo os cinco passos. Registre o tempo total (incluindo a revisão), os problemas encontrados na revisão e o que você mudaria na instrução da próxima vez.

- [ ] Dou tarefas pequenas, com plano aprovado e critério de pronto
- [ ] Reviso o diff completo de um agente como um pull request
- [ ] Rodo agentes em ambiente isolado, sem credenciais de produção
- [ ] Assumo a responsabilidade pelo código produzido por agentes
- [ ] Meço se o agente realmente ajudou e sigo a política da empresa sobre ferramentas e licenças

---

[← 30.3 Configurar assistentes para o projeto](03-configurar-assistentes-para-o-projeto.md) · [← Índice](README.md) · [30.5 Chamando modelos a partir do Spring →](05-chamando-modelos-a-partir-do-spring.md)
