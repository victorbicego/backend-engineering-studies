# 19.1 Princípios

- **Menor privilégio:** cada usuário, serviço, token e role tem apenas as permissões necessárias para a sua função, e nada mais. Se for comprometido, o estrago é limitado.
- **Defesa em profundidade:** várias camadas independentes de proteção (rede, autenticação, autorização, validação, criptografia, auditoria). Se uma falhar, as outras seguram.
- **Falhar fechado:** em caso de erro na verificação de permissão (o serviço de autorização está fora, o token não pode ser validado), **negue** o acesso, em vez de liberar.
- **Não confiar na entrada:** todo dado que vem de fora é validado: requisições, arquivos enviados, mensagens, headers, e até dados vindos de outros serviços internos.
- **Superfície de ataque mínima:** desligue o que não usa (endpoints do Actuator, portas, funcionalidades, dependências).
- **Segurança por padrão:** a configuração padrão deve ser a segura; abrir algo exige uma decisão explícita.
- **Não inventar criptografia nem protocolos:** use bibliotecas e padrões consolidados.

**Por que validar até dados de serviços internos?** Porque, no modelo de zero trust (aula 19.5), um serviço interno comprometido, com um bug ou com dados corrompidos é tão perigoso quanto um cliente externo. E dados que chegam por caminhos indiretos (um nome de devedor importado de um arquivo do credor e depois exibido numa tela) carregam o ataque para dentro: injeção de SQL ou de HTML armazenada em dados "confiáveis".

**Menor privilégio também vale para as pessoas.** Um operador que só atende devedores de uma carteira de credores não precisa ver todos os devedores. Acessos amplos "para facilitar" são exatamente o que transforma uma conta comprometida (ou um funcionário mal-intencionado) num vazamento grande.

```java
// Falhar fechado: qualquer erro na verificação nega o acesso
boolean podeVerFatura(Usuario u, Long faturaId) {
    try {
        return permissoes.verificar(u, faturaId);
    } catch (Exception e) {
        log.error("Falha ao verificar permissão; acesso negado", e);
        return false;                                   // nunca "return true" por precaução
    }
}
```

**Falhar fechado tem um custo**, e é por isso que precisa ser uma decisão: se o serviço de autorização cair, ninguém consegue acessar nada. A resposta não é falhar aberto, mas tornar a verificação mais confiável (cache das permissões por pouco tempo, réplicas do serviço) e, onde o negócio permitir, degradar só as funcionalidades não sensíveis (aula 12.7).

**Exercício:** revise um serviço do seu trabalho e encontre um exemplo concreto (bom ou ruim) de cada princípio. Para os ruins, descreva o risco e a correção.

- [ ] Sei aplicar cada princípio num exemplo concreto
- [ ] Valido dados vindos de serviços internos e de importações
- [ ] Sei o custo de falhar fechado e como reduzi-lo

---

[← Índice](README.md) · [19.2 OWASP Top 10 e API Security Top 10 →](02-owasp-top-10-e-api-security-top-10.md)
