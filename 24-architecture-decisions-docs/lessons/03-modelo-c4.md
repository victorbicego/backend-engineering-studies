# 24.3 Modelo C4

Diagramas de arquitetura costumam ser confusos: caixas e setas sem legenda, misturando níveis de detalhe, com ícones que ninguém entende. O **modelo C4**, de Simon Brown, organiza os diagramas em quatro níveis de zoom, como um mapa:

| Nível | Mostra | Para quem |
| --- | --- | --- |
| 1. Contexto | O sistema como uma única caixa, com os usuários e os sistemas externos com que se relaciona | Qualquer pessoa, inclusive de negócio |
| 2. Containers | As aplicações e os armazenamentos que compõem o sistema (serviços, front-ends, bancos, filas) e como se comunicam | Desenvolvedores, arquitetos, operação; o mais útil no dia a dia |
| 3. Componentes | As partes principais dentro de um container (módulos, componentes) | Desenvolvedores daquele container |
| 4. Código | Classes e interfaces | Raramente vale a pena desenhar à mão; a IDE gera |

Regras que tornam os diagramas úteis:

- Cada elemento com **nome**, **tipo** ("Serviço Spring Boot", "PostgreSQL") e **uma frase** de responsabilidade.
- Toda seta com **rótulo**: o que passa e como ("Publica eventos de pagamento \[Kafka\]", "Consulta faturas \[HTTPS/JSON\]").
- Uma **legenda** explicando cores e formas.
- Um título e o escopo do diagrama.

**Diagramas como código** (Structurizr DSL, PlantUML com a biblioteca C4, Mermaid) ficam no repositório, são revisados em pull request como o código, mostram diferenças no histórico, e por isso tendem a continuar atualizados. Com o Structurizr, um único modelo gera todos os níveis de diagrama. O Mermaid tem sintaxe de C4 compatível com a do PlantUML, mas com estilo fixo e recursos mais limitados que o Structurizr (confira a documentação da versão que você usa); serve para diagramas simples dentro do próprio Markdown.

**Por que níveis de zoom?** Porque cada público precisa de um nível diferente, e misturá-los num único diagrama não serve a ninguém. A pessoa de negócio quer saber com quais sistemas a plataforma conversa; o desenvolvedor novo quer saber quais serviços e bancos existem e como se falam; quem trabalha num serviço quer ver os módulos dele. Um diagrama com tudo isso junto tem cinquenta caixas e ninguém consegue lê-lo.

**E o C4 não mostra implantação nem comportamento?** O C4 tem diagramas complementares: de implantação (em quais ambientes, regiões e clusters cada container roda) e dinâmicos (a sequência de chamadas de um fluxo específico). Use-os quando o diagrama de containers não for suficiente para explicar uma questão.

```text
# Structurizr DSL (trecho)
workspace {
  model {
    devedor = person "Devedor" "Consulta e paga as suas dívidas"
    provedor = softwareSystem "Provedor de pagamento" "Processa débitos SEPA" { tags "Externo" }
    cobranca = softwareSystem "Plataforma de cobrança" {
      portal   = container "Portal" "Interface do devedor" "React"
      acordos  = container "Serviço de acordos" "Propõe e gerencia acordos" "Spring Boot"
      banco    = container "Banco de acordos" "" "PostgreSQL" { tags "Database" }
      kafka    = container "Barramento de eventos" "" "Kafka" { tags "Queue" }
    }
    devedor -> portal "Usa" "HTTPS"
    portal -> acordos "Propõe acordos" "HTTPS/JSON"
    acordos -> banco "Lê e grava" "JDBC"
    acordos -> kafka "Publica AcordoCriado" "Kafka"
    acordos -> provedor "Registra mandatos" "HTTPS"
  }
  views {
    systemContext cobranca "Contexto" "Plataforma de cobrança e seus vizinhos" {
      include *
      autoLayout
    }
    container cobranca "Containers" "Aplicações e armazenamentos da plataforma" {
      include *
      autoLayout
    }
    styles {
      element "Externo"  { background #999999 }
      element "Database" { shape Cylinder }
      element "Queue"    { shape Pipe }
    }
  }
}
```

Sem o bloco `styles`, as tags (`"Externo"`, `"Database"`, `"Queue"`) não mudam nada visualmente; é ele que faz o banco virar cilindro e o sistema externo ficar cinza, e o Structurizr gera a legenda a partir dessas tags. O título e a descrição de cada view (os dois textos entre aspas) cobrem a regra de título e escopo.

> **"Container" do C4 não é container Docker/Kubernetes.** No C4, container é qualquer aplicação ou armazenamento que precisa estar rodando para o sistema funcionar (um serviço, um front-end, um banco, uma fila). Um container do C4 pode rodar em vários containers Docker, ou em nenhum. Em entrevista, deixe essa distinção explícita.

**Exercício:** desenhe os níveis 1 e 2 do C4 do sistema em que você trabalha usando Structurizr DSL ou Mermaid, versionados no repositório. Mostre os diagramas a alguém de outro time e veja se a pessoa entende o sistema sem explicações adicionais.

- [ ] Sei desenhar os níveis de contexto e de containers
- [ ] Sei as regras que tornam um diagrama útil
- [ ] Mantenho diagramas como código no repositório
- [ ] Sei escolher o nível do C4 de acordo com o público
- [ ] Sei que "container" no C4 não é container Docker

## Tickets do projeto depois desta aula

Com esta aula concluída, implemente no [debt-collection-platform](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/backlog.md):

- [P4-21 — C4 diagrams as code](https://github.com/victorbicego/debt-collection-platform/blob/main/docs/tickets/P4-21-c4-diagrams-as-code.md)

---

[← 24.2 ADRs](02-adrs.md) · [← Índice](README.md) · [24.4 Documentação viva →](04-documentacao-viva.md)
