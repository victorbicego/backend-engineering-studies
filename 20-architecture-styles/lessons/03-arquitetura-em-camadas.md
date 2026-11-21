# 20.3 Arquitetura em camadas

O estilo mais comum em aplicações Spring:

```text
Apresentação   controllers, DTOs da API
     │
Negócio        services
     │
Persistência   repositories, entidades JPA
     │
Banco de dados
```

Cada camada só conhece a camada abaixo. É fácil de entender, de explicar a pessoas novas e de começar.

Os problemas aparecem com o tempo, à medida que o domínio fica mais complexo:

- **As regras de negócio ficam acopladas ao banco e ao framework:** os services trabalham diretamente com entidades JPA, com anotações e com lazy loading, e o modelo de negócio acaba sendo o modelo das tabelas.
- **Services enormes:** toda a regra vai para classes de serviço com milhares de linhas, e as entidades viram apenas dados com getters e setters (o modelo anêmico, tópico 21).
- **Mudanças atravessam todas as camadas:** um campo novo exige mexer no controller, no DTO, no service, na entidade, no repositório e na migração.
- **Testes difíceis:** testar uma regra de negócio exige subir o Spring e o banco, ou mockar camadas inteiras.
- **Organização por tipo técnico** (`controllers/`, `services/`, `repositories/`) espalha uma funcionalidade por vários pacotes e esconde o que o sistema faz.

A arquitetura em camadas continua adequada para sistemas simples, CRUDs e aplicações com pouca regra de negócio. Uma melhoria barata é **organizar os pacotes por funcionalidade** (`acordos/`, `pagamentos/`, cada um com as suas camadas dentro), o que já aproxima o código do monólito modular (aula 20.5).

**Camadas estritas ou relaxadas?** Em camadas estritas, cada uma só fala com a imediatamente abaixo; em relaxadas, a apresentação pode chamar a persistência diretamente para leituras simples. Relaxar evita services que só repassam chamadas (o "anti-padrão do sumidouro"), mas abre espaço para regras de negócio escaparem para o controller. A decisão deve ser explícita e verificada (ArchUnit, aula 5.8), e não um acidente.

**Exercício:** escolha uma regra de negócio do seu sistema e conte por quantas camadas e pacotes ela está espalhada, e quanto do teste dela depende de Spring ou de banco. Reorganize um pacote por funcionalidade em vez de por tipo técnico.

- [ ] Sei as vantagens e os problemas da arquitetura em camadas
- [ ] Sei organizar pacotes por funcionalidade
- [ ] Sei a diferença entre camadas estritas e relaxadas

---

[← 20.2 Trade-offs](02-trade-offs.md) · [← Índice](README.md) · [20.4 Hexagonal, Onion e Clean Architecture →](04-hexagonal-onion-e-clean-architecture.md)
