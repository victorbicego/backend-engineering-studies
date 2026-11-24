# 31.8 O ciclo de vida do tenant

Com dezenas ou centenas de clientes, criar, mudar e encerrar tenants à mão vira gargalo e fonte de erros. Cada etapa precisa ser automatizada:

- **Onboarding:** criar o registro do tenant; o banco ou schema, se for o caso (com IaC ou migrações, tópicos 16 e 7); usuários e papéis no servidor de autorização (com a claim de tenant, aula 31.3); configuração inicial; integrações; e verificação automática de que tudo funciona. Um processo idempotente, que pode ser repetido sem efeito duplicado se falhar no meio (uma saga, tópico 9).
- **Mudança de camada:** mover um tenant que cresceu da tabela compartilhada para um banco dedicado. É uma migração de dados como as do tópico 22: copiar, sincronizar, conciliar, trocar o roteamento, com plano de volta.
- **Exportação:** clientes pedem os seus dados (por contrato, ao sair, ou por exigência de auditoria) num formato combinado.
- **Estados intermediários:** entre "ativo" e "excluído" existem estados como **suspenso** (inadimplência do próprio credor: bloqueia o acesso, mantém os dados), **somente leitura** e **período de carência** pós-contrato (para exportar dados e desfazer um engano antes da exclusão definitiva). Modele o ciclo de vida do tenant como uma máquina de estados explícita, e não como um booleano `ativo`.
- **Offboarding e exclusão:** ao fim do contrato, apagar todos os dados do tenant, em **todas** as cópias (tópico 13): banco, réplicas, caches, índices de busca, data warehouse, arquivos no S3, filas e backups, respeitando os prazos legais de retenção (obrigações contábeis e fiscais podem exigir guardar parte dos dados mesmo depois do pedido de exclusão: confirme os prazos com o jurídico). Com tabela compartilhada, isso é um `DELETE` cuidadoso em muitas tabelas, em lotes pequenos, na ordem das chaves estrangeiras (filhos antes dos pais), para não segurar bloqueios nem inflar o WAL; com banco dedicado, é desligar o banco. Para backups e eventos imutáveis, o **crypto-shredding** (uma chave de criptografia por tenant, apagada no fim) resolve o que não dá para apagar fisicamente. Ele tem custo: gestão de chaves por tenant num KMS, rotação, e uma janela de espera na exclusão da chave (na AWS KMS, de 7 a 30 dias).
- **Backup e restauração por tenant:** "o credor X apagou dados por engano, restaure só os dele" é trivial com banco dedicado e trabalhoso com tabela compartilhada (restaurar o banco inteiro numa instância separada e copiar as linhas do tenant, tópico 7). Esse requisito influencia a escolha do modelo de isolamento.

```java
// Onboarding como uma sequência de passos idempotentes, com estado persistido
enum PassoOnboarding { REGISTRO, BANCO, IDENTIDADE, CONFIGURACAO, VERIFICACAO, CONCLUIDO }

void executarOnboarding(NovoTenant pedido) {
    var processo = processos.buscarOuCriar(pedido.id());   // retoma do último passo concluído
    while (processo.passoAtual() != PassoOnboarding.CONCLUIDO) {
        switch (processo.passoAtual()) {
            case REGISTRO     -> tenants.registrarSeNaoExiste(pedido);
            case BANCO        -> provisionamento.garantirBanco(pedido);          // cria só se não existir
            case IDENTIDADE   -> identidade.garantirRealmEUsuarios(pedido);
            case CONFIGURACAO -> configuracoes.aplicarPadrao(pedido);
            case VERIFICACAO  -> verificador.testarFluxoCompleto(pedido);
            case CONCLUIDO    -> { }
        }
        processo.avancar();
        processos.salvar(processo);
    }
}
```

**Por que o onboarding precisa ser idempotente?** Porque ele envolve vários passos (registro, banco ou schema, migrações, usuários, configuração) e qualquer um pode falhar no meio. Se rodar de novo for seguro (cada passo verifica se já foi feito), a recuperação é só repetir; se não for, cada falha vira uma limpeza manual arriscada. É a mesma lógica dos Jobs do Kubernetes (aula 14.8) e das migrações.

**E a exclusão, com os backups?** Os dados do tenant continuam nos backups até eles expirarem. A política precisa dizer isso explicitamente, e uma restauração futura precisa reaplicar a exclusão (aula 7.10).

**Exercício:** implemente no projeto integrador o onboarding idempotente de um credor e o offboarding com exclusão de todas as cópias dos dados (banco, cache, índice de busca, arquivos). Escreva um teste que interrompe o onboarding no meio e verifica que a retomada termina sem duplicar nada.

- [ ] Sei automatizar onboarding e offboarding de tenants de forma idempotente
- [ ] Sei mover um tenant entre camadas com segurança
- [ ] Sei apagar todos os dados de um tenant, incluindo backups com crypto-shredding
- [ ] Sei por que o onboarding de tenants deve ser idempotente
- [ ] Modelo o ciclo de vida do tenant com estados (suspenso, carência, excluído)

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-17 — Tenant onboarding and offboarding](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-17-tenant-onboarding-and-offboarding.md)

---

[← 31.7 Configuração e personalização por tenant](07-configuracao-e-personalizacao-por-tenant.md) · [← Índice](README.md) · [31.9 Segurança e testes de isolamento →](09-seguranca-e-testes-de-isolamento.md)
