# 31.9 Segurança e testes de isolamento

O vazamento entre tenants raramente acontece na consulta principal, que todo mundo revisa. Acontece nos lugares esquecidos:

- **Caches** com chave sem o tenant: o resultado calculado para um credor é servido a outro (tópico 11).
- **Índices de busca** sem filtro por tenant (tópico 13).
- **Arquivos no S3** sem prefixo nem permissões por tenant, ou com URLs pré-assinadas geradas sem verificar o dono (tópico 15).
- **SQL nativo** e relatórios fora do filtro automático (aula 31.4).
- **Jobs** que processam "todos" e misturam dados.
- **Logs, métricas e mensagens de erro** que expõem dados de outro tenant.
- **Identificadores sequenciais** que permitem adivinhar recursos de outros (combinado com falta de verificação de dono, o BOLA do tópico 19).

```java
// Cache: o tenant faz parte da chave
@Cacheable(cacheNames = "resumoDevedor", key = "T(com.exemplo.TenantAtual).obrigatorio().valor() + ':' + #devedorId")
ResumoDevedor resumo(String devedorId) { ... }

// S3: o prefixo organiza, mas não isola. Primeiro confirme, numa consulta já filtrada por tenant, que a carta é do tenant
var carta = cartas.buscar(cartaId).orElseThrow();
String chave = "tenants/" + TenantAtual.obrigatorio().valor() + "/cartas/" + carta.id() + ".pdf";
```

**O prefixo por tenant no S3 é organização, não fronteira de isolamento.** Quem tiver credenciais com acesso ao bucket inteiro lê qualquer prefixo. O isolamento real vem do IAM: credenciais temporárias (STS) com uma *session policy* limitada ao prefixo do tenant (ou ABAC, com o tenant numa tag da sessão), ou um bucket por tier. Uma URL pré-assinada tem as permissões de quem a assinou, então assine com credenciais restritas ao prefixo do tenant, e só depois da verificação de dono acima.

O mais importante é ter **testes automatizados de isolamento**, que rodam a cada build: criam dados em dois tenants e tentam, de todas as formas, acessar os dados de um a partir do outro. Conecte o `DataSource` do teste com o papel sem privilégios da aula 31.4 (não o superusuário do Testcontainers), senão o RLS não é exercitado.

```java
@SpringBootTest @Testcontainers
class IsolamentoEntreTenantsIT {

    @Test
    void credor_b_nao_ve_dividas_do_credor_a_por_nenhum_caminho() {
        var dividaDeA = comoTenant("credor-a", () -> {
            var divida = dividas.criar(umaDivida());
            resumos.resumo(divida.devedorId());     // aquece o cache como A; sem isso o teste passa mesmo com chave sem tenant
            // garanta também que o índice de busca já contém a dívida de A (refresh do índice), senão "vazio" não prova nada
            return divida;
        });

        comoTenant("credor-b", () -> {
            assertThat(dividas.buscar(dividaDeA.id())).isEmpty();                    // repositório JPA
            assertThat(relatorios.dividasEmAberto()).noneMatch(d -> d.id().equals(dividaDeA.id()));   // SQL nativo
            assertThat(busca.porNome(dividaDeA.devedor().nome())).isEmpty();         // índice de busca
            assertThat(resumos.resumo(dividaDeA.devedorId())).isNull();             // cache: com chave sem tenant, devolveria o resumo de A
            return null;
        });

        api.comTokenDoTenant("credor-b").get("/dividas/" + dividaDeA.id()).andExpect(status().isNotFound());   // HTTP
    }
}
```

Note o `404` em vez de `403`: responder "proibido" confirmaria que o recurso existe para outro tenant. Para quem não é dono, o recurso simplesmente não existe.

Uma regra ArchUnit (tópico 5) pode exigir que todo repositório passe pela camada que aplica o tenant, e revisões de código devem tratar qualquer consulta nova sem tenant como bloqueante.

**Como testar o isolamento de forma sistemática?** Crie dois tenants nos testes de integração, com dados parecidos, e para cada endpoint e cada consumidor verifique que o tenant A nunca vê, altera ou conta dados do B. Um teste genérico que percorre todos os endpoints (pela lista de rotas do Spring) evita que um endpoint novo nasça sem o teste. Somado a uma regra ArchUnit que proíbe repositórios sem filtro de tenant (aula 5.8), o isolamento deixa de depender da memória das pessoas.

**Exercício:** liste todos os lugares do projeto integrador onde dados ficam guardados ou passam (banco, cache, busca, arquivos, filas, logs) e escreva um teste de isolamento para cada um. Depois introduza de propósito um vazamento (uma chave de cache sem tenant) e confirme que um teste falha.

- [ ] Conheço os lugares onde vazamentos entre tenants costumam acontecer
- [ ] Tenho testes automatizados de isolamento para todos os caminhos de dados
- [ ] Trato qualquer acesso a dados sem tenant como bloqueante em revisões
- [ ] Testo o isolamento entre tenants de forma automática para todos os endpoints
- [ ] Sei que o prefixo no S3 não isola e que o isolamento vem do IAM

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-18 — Isolation tests for every data path](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-18-isolation-tests-for-every-data-path.md)

**Versões verificadas em nov/2026:** Java 25, Spring Boot 4.1 (Testcontainers 2.0)

---

[← 31.8 O ciclo de vida do tenant](08-o-ciclo-de-vida-do-tenant.md) · [← Índice](README.md) · [31.10 Projeto: o projeto integrador como plataforma multi-tenant →](10-projeto-o-projeto-integrador-como-plataforma-multi-tenant.md)
