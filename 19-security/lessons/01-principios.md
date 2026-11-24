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
// Falhar fechado: se não for possível verificar, o acesso NÃO é liberado.
// Mas "negado" e "não consegui verificar" são situações diferentes, e o sistema precisa distinguir.
void exigirAcessoAFatura(Usuario u, Long faturaId) {
    final boolean permitido;
    try {
        permitido = permissoes.verificar(u, faturaId);
    } catch (ServicoAutorizacaoIndisponivelException e) {
        metricas.falhaAutorizacao().increment();               // alerta: é um incidente, não uma negação
        throw new ServicoIndisponivelException("Verificação de permissão indisponível", e);  // vira 503
    }
    if (!permitido) {
        throw new AcessoNegadoException(u.id(), faturaId);    // vira 403 (e entra na auditoria)
    }
}
```

Por que não um `catch (Exception e) { return false; }`? Ele também falha fechado, mas transforma uma queda do serviço de autorização num **403 silencioso para todos**: ninguém recebe um alerta, os usuários acham que perderam o acesso, e o suporte procura o problema no lugar errado. Capturar `Exception` genérica ainda engole bugs (um `NullPointerException` vira "acesso negado") e uma `InterruptedException` sem restaurar a interrupção da thread (`Thread.currentThread().interrupt()`). O padrão é negar **e** sinalizar: 503 com métrica e alerta para falha de infraestrutura, 403 só para uma negação de verdade.

**Falhar fechado tem um custo**, e é por isso que precisa ser uma decisão: se o serviço de autorização cair, ninguém consegue acessar nada. A resposta não é falhar aberto, mas tornar a verificação mais confiável (cache das permissões por pouco tempo, réplicas do serviço) e, onde o negócio permitir, degradar só as funcionalidades não sensíveis (aula 12.7).

**Exercício:** revise um serviço do seu trabalho e encontre um exemplo concreto (bom ou ruim) de cada princípio. Para os ruins, descreva o risco e a correção.

- [ ] Sei aplicar cada princípio num exemplo concreto
- [ ] Valido dados vindos de serviços internos e de importações
- [ ] Sei o custo de falhar fechado e como reduzi-lo
- [ ] Distingo "acesso negado" (403) de "não foi possível verificar" (503 com alerta)

---

[← Índice](README.md) · [19.2 OWASP Top 10 e API Security Top 10 →](02-owasp-top-10-e-api-security-top-10.md)
