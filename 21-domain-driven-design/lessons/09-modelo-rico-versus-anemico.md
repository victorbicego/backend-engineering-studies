# 21.9 Modelo rico versus anêmico

No **modelo anêmico**, as entidades são apenas dados com getters e setters, e toda a regra fica em classes de serviço. Martin Fowler o chamou de antipadrão para domínios complexos:

```java
// Anêmico: a regra está no service; nada impede outro código de fazer acordo.setStatus(QUEBRADO) sem verificar nada
@Service
class AcordoService {
    void registrarPagamento(Long acordoId, int numero, BigDecimal valor) {
        var acordo = repo.findById(acordoId).orElseThrow();
        if (!acordo.getStatus().equals("ATIVO")) throw new IllegalStateException();
        var parcela = acordo.getParcelas().get(numero - 1);
        if (valor.compareTo(parcela.getValor()) < 0) throw new IllegalArgumentException();
        parcela.setPaga(true);
        parcela.setDataPagamento(LocalDate.now());
        if (acordo.getParcelas().stream().allMatch(Parcela::isPaga)) acordo.setStatus("CUMPRIDO");
    }
}
```

Em domínios simples, funciona. Em domínios complexos, as regras se espalham e se duplicam por vários services (o service de pagamentos, o job de conciliação, o endpoint administrativo), cada um com uma versão ligeiramente diferente, e qualquer código pode deixar uma entidade num estado inválido.

**Por que o modelo anêmico é tão comum?** Porque é o caminho que os frameworks sugerem por padrão (entidades com getters e setters geradas pela IDE, services com `@Transactional`), e porque, no começo de um projeto, as regras são poucas e cabem em qualquer lugar. O problema aparece com o crescimento: cada novo caso de uso copia uma parte da regra, e os setters públicos permitem que qualquer código deixe a entidade num estado que nenhuma regra permitiria.

No **modelo rico**, o comportamento fica junto dos dados que ele protege (como na aula 21.8): `acordo.registrarPagamentoDeParcela(...)`. Os serviços da camada de aplicação ficam finos: carregam o agregado, chamam um método e salvam.

```java
// Rico: o service de aplicação só orquestra
@Transactional
public void registrarPagamento(RegistrarPagamento cmd) {
    var acordo = acordos.buscar(cmd.acordoId()).orElseThrow();   // o adaptador carrega com OPTIMISTIC_FORCE_INCREMENT (aula 21.8)
    acordo.registrarPagamentoDeParcela(cmd.numeroParcela(), cmd.valor(), LocalDate.now(clock));
    acordos.salvar(acordo);                      // e os eventos do agregado são publicados
}
```

Anêmico não é sempre errado: para partes com pouca regra (um cadastro, uma configuração), é mais simples e suficiente. O nome do estilo adequado a isso é **Transaction Script** (Martin Fowler, *Patterns of Enterprise Application Architecture*): um procedimento por caso de uso, com a regra no próprio service, muitas vezes com **Active Record** para a persistência. É a escolha certa para subdomínios *supporting* e *generic* (aula 21.3) e a resposta de entrevista para "quando **não** usar modelo rico". Use o modelo rico onde está a complexidade, normalmente no core.

**Exercício:** encontre no seu código uma regra de negócio implementada no estilo anêmico e repetida em mais de um lugar. Mova-a para o modelo, remova os setters que permitiam burlá-la e ajuste os chamadores.

- [ ] Sei identificar um modelo anêmico e os seus riscos
- [ ] Sei mover regras de services para o modelo
- [ ] Sei quando o modelo anêmico é aceitável, e que o estilo se chama Transaction Script
- [ ] Sei por que o modelo anêmico se degrada com o crescimento do sistema

---

[← 21.8 Invariantes](08-invariantes.md) · [← Índice](README.md) · [21.10 DDD e microsserviços →](10-ddd-e-microsservicos.md)
