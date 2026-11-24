# 23.7 Exemplo completo: sistema de lembretes de cobrança

**1. Requisitos.** Funcionais: enviar lembretes de dívidas por e-mail, SMS e carta, segundo uma **régua** configurável por credor (por exemplo: dia 1 após o vencimento, e-mail; dia 7, SMS; dia 21, carta); respeitar **horários permitidos** (no fuso do devedor) e o **opt-out** de canais; **evitar enviar duas vezes** o mesmo lembrete (o que isso garante de verdade está na seção 5); **interromper a régua** quando a dívida for paga ou entrar em acordo, e **recomeçá-la** num novo ciclo se o acordo for quebrado. Não funcionais: 5 milhões de dívidas ativas; cerca de 2 milhões de lembretes por dia; picos no início do mês; 99% dos lembretes enviados em até 15 minutos do horário previsto; histórico de todos os contatos por exigência de auditoria. Fora do escopo: o conteúdo das mensagens e o design dos templates.

**2. Estimativas.** 2 milhões por dia ≈ 20 a 25 por segundo em média (100 mil segundos por dia dão 20; o valor exato é 23); com picos de 10 vezes, cerca de 200 a 250 por segundo. Histórico: 2 milhões × 2 KB × 365 ≈ 1,5 TB por ano; com 3 réplicas e índices, algo como 4 a 5 TB de disco por ano. Conclusão: a vazão cabe num banco relacional e em poucos workers; o histórico precisa de particionamento por mês e política de retenção.

**3. API e modelo de dados (resumo).** Os endpoints principais:

```text
PUT  /credores/{id}/regua               define a régua do credor (etapas, canais, atrasos)
GET  /dividas/{id}/lembretes            consulta o status dos lembretes (agendados, enviados, falhos)
POST /dividas/{id}/lembretes/cancelar   cancela a régua manualmente (a regra de negócio também cancela por evento)
PUT  /devedores/{id}/preferencias-contato   opt-out por canal, fuso e janela de horário
```

```sql
-- Agendamentos dos ciclos de régua ATIVOS: ao fim do ciclo (tudo enviado, cancelado ou falho de vez),
-- as linhas vão para o histórico. É isso que mantém a tabela pequena.
CREATE TABLE lembrete_agendado (
  id              uuid NOT NULL,
  divida_id       uuid NOT NULL,
  ciclo_regua_id  uuid NOT NULL,          -- novo ciclo quando a régua recomeça (ex.: acordo quebrado)
  canal           text NOT NULL,          -- EMAIL | SMS | CARTA
  etapa_regua     smallint NOT NULL,
  previsto_para   timestamptz NOT NULL,
  status          text NOT NULL,          -- PENDENTE | ENVIANDO | ENVIADO | CANCELADO | FALHOU
  enviando_ate    timestamptz,            -- lease: até quando o status ENVIANDO é válido
  tentativas      smallint NOT NULL DEFAULT 0,
  PRIMARY KEY (divida_id, id),
  UNIQUE (divida_id, ciclo_regua_id, etapa_regua, canal)   -- sem duplicidade de agendamento por construção
);
CREATE INDEX ON lembrete_agendado (previsto_para) WHERE status = 'PENDENTE';
-- A chave começa por divida_id para sobreviver ao particionamento por hash dessa coluna (ver seção 6):
-- em tabelas particionadas, toda chave única precisa incluir a coluna de partição.

-- Outbox: o comando de envio é gravado na mesma transação da mudança de status (aula 9.5)
CREATE TABLE outbox_comando (id uuid PRIMARY KEY, topico text NOT NULL, chave text NOT NULL,
                             payload jsonb NOT NULL, criado_em timestamptz NOT NULL DEFAULT now());

-- Modelo de leitura local, alimentado por eventos: de onde vem a "elegibilidade"
CREATE TABLE situacao_divida (divida_id uuid PRIMARY KEY, devedor_id uuid NOT NULL,
                              paga boolean NOT NULL, em_acordo boolean NOT NULL, versao bigint NOT NULL);
CREATE TABLE preferencias_contato (devedor_id uuid NOT NULL, canal text NOT NULL, opt_out boolean NOT NULL,
                                   fuso text NOT NULL, hora_inicio time NOT NULL, hora_fim time NOT NULL,
                                   PRIMARY KEY (devedor_id, canal));

-- Histórico de contatos: grande e só acrescentado, particionado por mês
-- (em tabelas particionadas, chaves únicas precisam incluir a coluna de partição)
CREATE TABLE contato_devedor (
  id          uuid NOT NULL,
  divida_id   uuid NOT NULL,
  canal       text NOT NULL,
  enviado_em  timestamptz NOT NULL,
  resultado   text NOT NULL,
  PRIMARY KEY (id, enviado_em)
) PARTITION BY RANGE (enviado_em);
```

**4. Desenho de alto nível.**

```text
Eventos de dívida (Kafka) ──► Planejador da régua ──► lembrete_agendado (PostgreSQL)
Eventos "pagamento registrado" / "acordo criado/quebrado" ──► situacao_divida (projeção local, com versão)
                                                            │
                              Despachante (workers, a cada minuto, FOR UPDATE SKIP LOCKED)
                              - verifica elegibilidade na projeção local: não paga, sem acordo, sem opt-out, horário permitido
                              - na MESMA transação: status ENVIANDO (com lease) + linha em outbox_comando
                                                            │
                              Relay do Outbox (CDC ou poller) ──► Kafka: lembretes-email, -sms, -carta
                                                            │
                   ┌─────────────────────────┬──────────────┴─────────────┐
            Envio de e-mail            Envio de SMS                Envio de cartas
            (provedor A)               (provedor B, rate limit)    (gráfica, arquivo em lote)
                   └──────────── eventos LembreteEnviado / LembreteFalhou ─┘
                                                            │
                          Atualiza o status e grava o Histórico de contatos (particionado, auditoria)

Varredura (reaper): ENVIANDO com enviando_ate vencido ──► volta para PENDENTE
Cancelamento: UPDATE dos PENDENTES da dívida, e a projeção impede o que ainda não foi agendado
```

**5. Aprofundamentos prováveis, e as respostas:**

- **O despachante muda o status e publica no Kafka: isso não é dual write?** Seria, sem o Outbox. Por isso o `UPDATE` para `ENVIANDO` e o `INSERT` em `outbox_comando` estão na mesma transação, e um relay publica o comando depois (aula 9.5). Se o processo cai no meio, nada foi confirmado e o lembrete continua `PENDENTE`; se cai depois do commit, o relay publica mesmo assim. Para o que já está `ENVIANDO` e nunca recebe resposta (o comando se perdeu, o consumidor morreu), o **lease** `enviando_ate` entra: uma varredura devolve a `PENDENTE` o que passou do prazo, e o SLO de 15 minutos fica protegido.
- **E o `FALHOU`?** Falhas temporárias (provedor fora, timeout) voltam a `PENDENTE` com `previsto_para` adiado por backoff e `tentativas + 1`; ao passar do limite de tentativas ou do horário útil da etapa, o status vira `FALHOU` definitivo, o histórico registra o resultado e, se o negócio quiser, uma regra de fallback (e-mail no lugar do SMS) agenda outro lembrete. Falhas permanentes (número inexistente) vão direto a `FALHOU`.
- **Então "nunca sai duplicado" é garantido?** Não, e prometer isso seria um erro. A unicidade de `(divida, ciclo, etapa, canal)` impede **agendar** duas vezes, e o Outbox com o lease garante que o comando é publicado **pelo menos uma vez**, nunca perdido. Mas enviar e-mail ou SMS não é transacional com o banco: o consumidor pode enviar e cair antes de registrar, e o reenvio duplica; e a maioria dos provedores não aceita chave de idempotência. O consumidor deduplica pelo ID do lembrete (grava o ID antes de enviar e usa a chave de idempotência do provedor quando existe), o que dá **no máximo uma vez com alta probabilidade**, com uma janela residual. A escolha do viés é decisão de negócio: para e-mail e SMS (barato), prefira uma duplicata a um lembrete perdido; para carta (cara e com efeito legal), prefira o oposto, marcando como enviado antes de gerar o arquivo. Meça a duplicata: contatos com o mesmo `lembrete_id` no histórico, conferidos com os relatórios de entrega dos provedores.
- **E se o provedor de SMS cair?** Circuit breaker e retries com backoff no consumidor (tópico 12); as mensagens se acumulam no tópico sem perda; alerta para o plantão; e, conforme a regra do negócio, fallback para e-mail após um tempo.
- **E o pico do início do mês?** Os despachantes e os consumidores escalam pelo lag do Kafka (KEDA, tópico 14); o rate limit por provedor protege os parceiros; e o planejador pode espalhar os horários dentro da janela permitida.
- **E se o devedor pagar um minuto antes do envio, ou o evento de pagamento chegar antes do agendamento?** A elegibilidade vem da projeção local `situacao_divida`, com versão, atualizada por eventos. O despachante a consulta imediatamente antes de gravar o comando, e o consumidor do canal confere de novo; a janela de corrida restante é de segundos e é aceita (e documentada) pelo negócio. A corrida inversa, o cancelamento chegar antes de o planejador criar o agendamento (os eventos vêm de tópicos diferentes, sem ordem global), é resolvida porque o planejador também consulta a projeção antes de agendar: o estado "paga" já está lá, e não há nada a cancelar com um `UPDATE`.
- **Auditoria e GDPR?** Cada envio gera um registro imutável no histórico, com canal, conteúdo (ou referência ao template e às variáveis), horário e resultado. Retenção conforme a exigência legal, com particionamento por mês para expirar barato. Sem dados pessoais nos logs e nas métricas; o opt-out e as preferências de contato são respeitados em cada envio.

**Por que um banco relacional e não Kafka para o agendamento?** Porque o requisito central é "enviar no horário certo, uma única vez, e cancelar se a dívida for paga". Um banco com índice por horário, restrição única, lease e `SKIP LOCKED` (aula 7.5) resolve isso com transações e consultas simples, e permite cancelar um lembrete com um `UPDATE`. O Kafka entra depois, para distribuir os envios por canal com escala independente e retenção. Mensagens atrasadas não são nativas no Kafka (aula 9.2), e cancelar uma mensagem já publicada é impossível.

**Por que separar o agendamento ativo do histórico?** Porque têm padrões de acesso opostos: o agendamento (só os ciclos ativos) é pequeno, muito consultado e alterado, e precisa da restrição única; o histórico é enorme, só cresce, e é consultado por devedor e por período. Juntos, a tabela de agendamento cresceria sem parar e as consultas do despachante ficariam lentas.

**6. Gargalos e evolução.** O ponto único de falha é o banco do agendamento: PostgreSQL com Multi-AZ. Com 10 vezes mais volume, particionar o agendamento por hash de `divida_id` (a chave única `(divida_id, ciclo_regua_id, etapa_regua, canal)` já inclui a coluna de partição, então a unicidade continua valendo) e aumentar as partições do Kafka; o relay do Outbox também escala por chave. Monitoramento: SLO de atraso entre o horário previsto e o envio, taxa de falha por provedor, lag de cada consumidor, lembretes cancelados por pagamento.

**Exercício:** apresente este exemplo em voz alta em 45 minutos, sem consultar o texto, e depois adapte o mesmo método a dois outros sistemas da lista do plano (por exemplo, o rate limiter distribuído e o sistema de pagamentos com conciliação), produzindo um documento curto e um diagrama para cada um.

- [ ] Consigo apresentar este exemplo em 45 minutos
- [ ] Consigo adaptar o método a outros sistemas
- [ ] Sei justificar a escolha do banco para o agendamento e do Kafka para os envios
- [ ] Sei evitar o dual write com Outbox e lease, e dizer o que a deduplicação garante de verdade

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-19 — System design of the platform at 10× scale](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-19-system-design-of-the-platform-at-10-scale.md)

**Versões verificadas em nov/2026:** PostgreSQL 19

---

[← 23.6 Comunicação na entrevista](06-comunicacao-na-entrevista.md) · [← Índice](README.md)
