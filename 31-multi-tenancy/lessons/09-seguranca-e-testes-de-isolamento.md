# 31.9 Segurança e testes de isolamento

O vazamento entre tenants raramente acontece na consulta principal, que todo mundo revisa. Acontece nos lugares esquecidos:

- **Caches** com chave sem o tenant: o resultado calculado para um credor é servido a outro (tópico 11).
- **Índices de busca** sem filtro por tenant (tópico 13).
- **Arquivos no S3** sem prefixo por tenant, ou com URLs pré-assinadas geradas sem verificar o dono (tópico 15).
- **SQL nativo** e relatórios fora do filtro automático (aula 31.4).
- **Jobs** que processam "todos" e misturam dados.
- **Logs, métricas e mensagens de erro** que expõem dados de outro tenant.
- **Identificadores sequenciais** que permitem adivinhar recursos de outros (combinado com falta de verificação de dono, o BOLA do tópico 19).

```java
// Cache: o tenant faz parte da chave
@Cacheable(cacheNames = "resumoDevedor", key = "T(com.exemplo.TenantAtual).obrigatorio().valor() + ':' + #devedorId")
ResumoDevedor resumo(String devedorId) { ... }

// S3: prefixo por tenant, e a URL só é gerada depois de verificar que o documento é do tenant
String chave = "tenants/" + TenantAtual.obrigatorio().valor() + "/cartas/" + cartaId + ".pdf";
```

O mais importante é ter **testes automatizados de isolamento**, que rodam a cada build: criam dados em dois tenants e tentam, de todas as formas, acessar os dados de um a partir do outro.

```java
@SpringBootTest @Testcontainers
class IsolamentoEntreTenantsIT {

    @Test
    void credor_b_nao_ve_dividas_do_credor_a_por_nenhum_caminho() {
        var dividaDeA = comoTenant("credor-a", () -> dividas.criar(umaDivida()));

        comoTenant("credor-b", () -> {
            assertThat(dividas.buscar(dividaDeA.id())).isEmpty();                    // repositório JPA
            assertThat(relatorios.dividasEmAberto()).noneMatch(d -> d.id().equals(dividaDeA.id()));   // SQL nativo
            assertThat(busca.porNome(dividaDeA.devedor().nome())).isEmpty();         // índice de busca
            assertThat(resumos.resumo(dividaDeA.devedorId())).isNull();             // cache
            return null;
        });

        api.comTokenDoTenant("credor-b").get("/dividas/" + dividaDeA.id()).andExpect(status().isNotFound());   // HTTP
    }
}
```

Uma regra ArchUnit (tópico 5) pode exigir que todo repositório passe pela camada que aplica o tenant, e revisões de código devem tratar qualquer consulta nova sem tenant como bloqueante.

**Como testar o isolamento de forma sistemática?** Crie dois tenants nos testes de integração, com dados parecidos, e para cada endpoint e cada consumidor verifique que o tenant A nunca vê, altera ou conta dados do B. Um teste genérico que percorre todos os endpoints (pela lista de rotas do Spring) evita que um endpoint novo nasça sem o teste. Somado a uma regra ArchUnit que proíbe repositórios sem filtro de tenant (aula 5.8), o isolamento deixa de depender da memória das pessoas.

**Exercício:** liste todos os lugares do projeto integrador onde dados ficam guardados ou passam (banco, cache, busca, arquivos, filas, logs) e escreva um teste de isolamento para cada um. Depois introduza de propósito um vazamento (uma chave de cache sem tenant) e confirme que um teste falha.

- [ ] Conheço os lugares onde vazamentos entre tenants costumam acontecer
- [ ] Tenho testes automatizados de isolamento para todos os caminhos de dados
- [ ] Trato qualquer acesso a dados sem tenant como bloqueante em revisões
- [ ] Testo o isolamento entre tenants de forma automática para todos os endpoints

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P6-18 — Isolation tests for every data path](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P6-18-isolation-tests-for-every-data-path.md)

---

[← 31.8 O ciclo de vida do tenant](08-o-ciclo-de-vida-do-tenant.md) · [← Índice](README.md) · [31.10 Projeto: o projeto integrador como plataforma multi-tenant →](10-projeto-o-projeto-integrador-como-plataforma-multi-tenant.md)
