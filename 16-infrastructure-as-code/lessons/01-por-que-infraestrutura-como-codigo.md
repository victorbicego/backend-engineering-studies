# 16.1 Por que infraestrutura como código

Infraestrutura criada com cliques no console tem problemas que aparecem com o tempo:

- **Ninguém sabe exatamente como foi configurada.** Quem criou saiu da empresa; a configuração só existe na própria nuvem.
- **Os ambientes divergem.** Staging tem um security group a mais, produção tem um parâmetro diferente no banco, e "funciona em staging" deixa de significar alguma coisa.
- **Não há revisão nem histórico.** Uma mudança errada no console vai direto para produção, sem pull request, sem aprovação e sem como saber o que mudou.
- **Recriar é manual e incerto.** Depois de um desastre, ou para criar uma nova região, alguém precisa lembrar de centenas de detalhes.

Com **infraestrutura como código**, a infraestrutura é descrita em arquivos num repositório e criada por ferramentas. Ela passa a ser **revisada em pull request**, **versionada** (o histórico mostra quem mudou o quê e quando), **reproduzível** em vários ambientes e regiões, e **documentada por si mesma**.

**Mas o console não é mais rápido?** Para criar um recurso uma vez, é. O custo aparece depois: na segunda vez (outro ambiente, outra região), na investigação de um incidente ("quem abriu esta porta?"), na recuperação de um desastre, e na auditoria. IaC troca um pouco de velocidade no começo por previsibilidade durante toda a vida da infraestrutura.

**IaC também é documentação que não envelhece.** Um diagrama de arquitetura num wiki fica desatualizado em semanas; o código é, por definição, o que está rodando (desde que ninguém mude nada pelo console, que é o ponto do próximo parágrafo).

A mudança mais importante é cultural: o console passa a ser só para **consultar**. Toda mudança passa pelo código. Exceções (um incidente que exige ação imediata) precisam ser trazidas para o código logo depois, senão a próxima execução desfaz a correção.

**Exercício:** escolha um recurso de nuvem do seu trabalho criado à mão (ou do projeto integrador, criado no tópico 15) e liste todas as configurações que precisariam ser lembradas para recriá-lo do zero. Depois verifique se ele já está em algum código de IaC.

- [ ] Sei explicar os problemas que IaC resolve
- [ ] Entendo por que o console deve ser só para consulta
- [ ] Sei explicar o custo de longo prazo da infraestrutura criada à mão

---

[← Índice](README.md) · [16.2 Declarativo versus imperativo →](02-declarativo-versus-imperativo.md)
