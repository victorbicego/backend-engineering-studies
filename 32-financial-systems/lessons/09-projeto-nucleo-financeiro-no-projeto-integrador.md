# 32.9 Projeto: núcleo financeiro no projeto integrador

O projeto junta as aulas num núcleo financeiro do projeto integrador. É um excelente diferencial para vagas em bancos, seguradoras e fintechs, porque mostra que você domina os problemas que eles têm todos os dias.

1. **Dinheiro** (aula 32.1): o value object completo, com divisão e distribuição sem perda de centavos e testes de propriedade.
2. **Ledger** (aula 32.2): todos os movimentos de dinheiro como lançamentos balanceados e imutáveis; nenhuma coluna de saldo atualizada diretamente.
3. **Pagamentos** (aula 32.3): máquina de estados com devoluções tardias.
4. **Integração bancária** (aula 32.4): leitura de `camt.053` e geração de `pain.001`, validados contra os schemas.
5. **Conciliação** (aula 32.5): em camadas, com fila de exceções e métricas.
6. **Repasse aos credores** (aula 32.6): fluxo completo, idempotente e conciliado.
7. **Juros** (aula 32.7): taxa variável, dias úteis e casos de referência.
8. **Controles** (aula 32.8): alçadas, quatro olhos e auditoria.
9. **Verificação contínua:** um job diário que confere que a soma do ledger é zero, que os saldos derivados batem com os materializados, e que nenhum movimento bancário ficou sem tratamento por mais de dois dias, com alertas (tópico 17).

**Por que este é o último projeto?** Porque ele junta quase tudo o que foi estudado: modelagem de dinheiro e de domínio (tópicos 1, 21 e 32), transações e locks (tópico 7), idempotência e mensageria (tópicos 8 e 9), consistência distribuída (tópico 10), resiliência com parceiros (tópico 12), auditoria e segurança (tópico 19) e documentação das decisões (tópicos 24 e 26). É também um ótimo material para entrevistas: um sistema financeiro bem feito, com as decisões explicadas, demonstra exatamente o que se espera de um sênior ou staff.

**Exercício:** este é um projeto de várias semanas, não de uma tarde. Implemente em marcos, cada um com um critério de aceite verificável por teste:

| Marco | Etapas | Critério de aceite |
|---|---|---|
| 1. Fundação | 1 e 2 | testes de propriedade mostram que nenhuma operação de `Dinheiro` perde centavos e que todo lançamento soma zero; não existe `UPDATE` de saldo no código |
| 2. Dinheiro entrando | 3, 4 e 5 | um `camt.053` de teste com 1.000 movimentos é importado; mais de 95% conciliam sozinhos e o resto aparece na fila de exceções; uma devolução tardia reverte o pagamento no ledger |
| 3. Dinheiro saindo | 6 | um teste derruba o processo entre enviar o `pain.001` e registrar o envio, e o repasse não é pago duas vezes (aula 32.6) |
| 4. Regras e controles | 7 e 8 | os 15 casos de referência de juros passam; um usuário não consegue aprovar o próprio desconto, e duas aprovações simultâneas lançam uma vez só |
| 5. Operação | 9 | o job diário roda, e um saldo materializado alterado à mão (aula 32.2) dispara o alerta |

Depois, escreva um design doc (tópico 26) explicando o desenho do ledger e do fluxo de repasse, com as alternativas consideradas. Use esse design doc como base para a sua história de "projeto mais complexo" em entrevistas.

- [ ] Implementei um núcleo financeiro com ledger, conciliação e controles
- [ ] Consigo explicar o desenho e as alternativas em entrevistas
- [ ] Consigo explicar como o núcleo financeiro usa os conceitos dos tópicos anteriores

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-28 — Daily financial invariant checks](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-28-daily-financial-invariant-checks.md)
- [P6-29 — Version 1.0](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-29-version-1-0.md)

---

[← 32.8 Auditoria, controles e regulação](08-auditoria-controles-e-regulacao.md) · [← Índice](README.md)
