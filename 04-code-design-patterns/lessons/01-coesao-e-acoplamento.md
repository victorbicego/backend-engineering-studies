# 4.1 Coesão e acoplamento

Coesão e acoplamento são os dois conceitos que explicam quase todos os outros princípios de design. Se você entender bem estes dois, SOLID, padrões de projeto, camadas, módulos e microsserviços passam a ser variações da mesma ideia em escalas diferentes.

## As definições

**Coesão** mede o quanto as partes de um módulo pertencem juntas. Uma classe coesa tem um único propósito claro, e todos os seus métodos trabalham sobre os mesmos dados e mudam pelos mesmos motivos. **Acoplamento** mede o quanto um módulo depende de detalhes de outro. Com acoplamento alto, mudar uma coisa obriga a mudar várias outras, e os testes ficam difíceis porque tudo depende de tudo.

O objetivo é sempre **alta coesão e baixo acoplamento**: juntar o que muda junto, separar o que muda por motivos diferentes. "Módulo" aqui pode ser um método, uma classe, um pacote, um serviço ou um time; o princípio vale em todas as escalas.

```java
// Baixa coesão: três responsabilidades sem relação na mesma classe
class CobrancaUtils {
    static BigDecimal calcularJuros(Divida d) { ... }
    static String formatarCpf(String cpf) { ... }
    static void enviarEmail(String para, String texto) { ... }
}

// Acoplamento alto: conhece a estrutura interna de vários objetos
String cidade = pedido.getCliente().getEndereco().getCidade().toUpperCase();

// Coeso e pouco acoplado: cada conhecimento no seu lugar
class Divida { Dinheiro jurosAte(LocalDate data) { ... } }
record Cpf(String valor) { String formatado() { ... } }
interface Notificador { void notificar(Devedor d, Mensagem m); }
```

## Os tipos de acoplamento

Nem todo acoplamento é igual. Do mais tolerável ao mais perigoso:

- **Por dados:** um módulo passa a outro só os valores de que ele precisa (`calcularJuros(principal, taxa, dias)`). O mais saudável.
- **Por estrutura:** um módulo recebe um objeto grande e usa só uma parte dele, ou navega dentro dele (`pedido.getCliente().getEndereco()`). Qualquer mudança na estrutura afeta quem navega.
- **Por controle:** um módulo passa uma flag que diz ao outro como trabalhar (`gerarRelatorio(true, false)`). Quem chama precisa conhecer a lógica interna de quem é chamado.
- **Por estado compartilhado:** dois módulos leem e escrevem a mesma variável global, a mesma tabela do banco ou o mesmo cache. Ninguém sabe quem mudou o quê. Em sistemas distribuídos, o banco compartilhado entre serviços é a forma mais cara desse acoplamento (tópico 20).
- **Temporal:** um módulo só funciona se outro tiver feito algo antes, ou se estiver disponível agora (chamadas síncronas em cadeia; tópico 9).

## Sinais no código

Sinais de baixa coesão:

- classes chamadas `Utils`, `Manager`, `Helper` ou `Processor`, que viram depósitos de tudo;
- métodos que não usam nenhum campo da própria classe;
- uma classe que você descreve usando "e" várias vezes;
- grupos de campos usados só por alguns métodos (a classe são duas coisas juntas).

Sinais de acoplamento alto:

- cadeias de getters;
- mudanças que sempre vêm em pares em arquivos diferentes;
- testes que precisam montar dezenas de objetos (ou mocks) para testar uma regra simples;
- uma classe que importa muitos pacotes diferentes;
- dificuldade de reutilizar uma parte sem levar o resto junto.

## Uma pergunta para code reviews

**"Se essa regra mudar, quantos arquivos eu preciso tocar?"** A resposta ideal é "um". Se a regra "juros só incidem a partir do dia seguinte ao vencimento" aparece em três classes, a coesão está baixa: o conhecimento está espalhado, e cedo ou tarde uma cópia vai divergir das outras.

## Acoplamento zero não existe

Algum acoplamento é inevitável: um sistema é justamente um conjunto de partes que colaboram. O objetivo não é eliminar dependências, mas **escolhê-las**: depender de abstrações estáveis (interfaces pequenas, contratos de API, eventos com schema) em vez de detalhes que mudam (estrutura interna de objetos, tabelas de outro módulo, implementações concretas). E tornar as dependências **explícitas** (parâmetros, construtores) em vez de escondidas (estado global, singletons estáticos).

**Coesão alta também tem limite:** dividir tudo em classes minúsculas espalha uma única regra por dez arquivos, o que também é baixa coesão, só que no nível do pacote. Uma classe de 300 linhas com uma única responsabilidade é melhor que dez classes de 30 linhas que só fazem sentido juntas.

**Exercício:** escolha um pacote do seu projeto e, para cada classe, escreva numa frase qual é a sua responsabilidade. As classes que precisaram de "e" na frase são candidatas a divisão. Depois escolha uma regra de negócio e conte quantos arquivos precisariam mudar se ela mudasse.

- [ ] Sei explicar coesão e acoplamento com exemplos do meu código
- [ ] Conheço os tipos de acoplamento e sei quais são mais perigosos
- [ ] Reconheço os sinais de baixa coesão e de acoplamento alto
- [ ] Uso a pergunta "quantos arquivos mudam?" em code reviews
- [ ] Sei que o objetivo é escolher dependências estáveis, não eliminá-las

---

[← Índice](README.md) · [4.2 SOLID →](02-solid.md)
