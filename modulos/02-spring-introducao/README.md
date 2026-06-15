# Módulo 02 — Ecossistema Spring

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Entender o que é o Spring Framework e sua história
- Compreender Inversão de Controle (IoC) e Injeção de Dependência (DI)
- Conhecer os principais projetos do ecossistema Spring
- Entender o papel do Spring Boot no ecossistema
- Reconhecer as anotações fundamentais do Spring

---

## 2.1 O Problema que o Spring Resolve

Imagine uma aplicação Java sem framework:

```java
// ❌ Sem Spring — alto acoplamento, código difícil de testar
public class ServicoCliente {

    // Você cria as dependências — tudo acoplado
    private RepositorioCliente repositorio = new RepositorioClienteMySQL();
    private ServicoEmail email = new ServicoEmailGmail();
    private Logger logger = new LoggerConsole();

    public void cadastrar(Cliente c) {
        logger.log("Cadastrando " + c.getNome());
        repositorio.salvar(c);
        email.enviarBoasVindas(c.getEmail());
    }
}
// Problema: trocar o banco de dados exige alterar ServicoCliente.
// Como testar sem banco real? Impossível sem refatoração.
```

```java
// ✅ Com Spring — baixo acoplamento, testável
@Service
public class ServicoCliente {

    // Spring injeta as dependências — você depende de interfaces
    private final RepositorioCliente repositorio;
    private final ServicoEmail email;

    public ServicoCliente(RepositorioCliente repositorio, ServicoEmail email) {
        this.repositorio = repositorio;
        this.email = email;
    }

    public void cadastrar(Cliente c) {
        repositorio.salvar(c);
        email.enviarBoasVindas(c.getEmail());
    }
}
// Spring decide qual implementação injetar.
// Para testar: injete mocks. Para trocar banco: só mude a config.
```

---

## 2.2 Inversão de Controle (IoC)

**IoC (Inversion of Control)** é um princípio: em vez de você criar suas dependências, o framework as cria e entrega para você.

```
Sem IoC:   Você controla a criação das dependências
Com IoC:   O framework controla — você só declara o que precisa
```

O coração do IoC no Spring é o **ApplicationContext** (o "contêiner IoC"):

```
ApplicationContext (contêiner Spring)
    │
    ├── Bean: ServicoCliente
    ├── Bean: RepositorioClienteJPA
    ├── Bean: ServicoEmailSMTP
    └── Bean: ConfiguracaoBancoDados
```

O contêiner:
1. Escaneia as classes anotadas
2. Cria objetos (Beans) gerenciados
3. Resolve as dependências entre eles
4. Injeta onde necessário

---

## 2.3 Injeção de Dependência (DI)

**DI (Dependency Injection)** é a implementação do IoC. O Spring injeta dependências de 3 formas:

### 1. Injeção por Construtor (✅ recomendada)

```java
@Service
public class ServicoCliente {

    private final RepositorioCliente repositorio;  // final = imutável

    // Spring detecta o único construtor e injeta automaticamente
    public ServicoCliente(RepositorioCliente repositorio) {
        this.repositorio = repositorio;
    }
}
```

Vantagens: imutabilidade, clareza, facilita testes unitários.

### 2. Injeção por Campo com @Autowired (⚠️ evitar)

```java
@Service
public class ServicoCliente {

    @Autowired  // Spring injeta diretamente no campo
    private RepositorioCliente repositorio;
}
```

Desvantagens: campo mutável, dificulta testes, "mágica" invisível.

### 3. Injeção por Setter (rara, para dependências opcionais)

```java
@Service
public class ServicoCliente {
    private RepositorioCliente repositorio;

    @Autowired(required = false)
    public void setRepositorio(RepositorioCliente repositorio) {
        this.repositorio = repositorio;
    }
}
```

---

## 2.4 Beans — Os Objetos Gerenciados pelo Spring

Um **Bean** é qualquer objeto que o Spring cria e gerencia no contêiner IoC.

### Como declarar um Bean

```java
// Via anotações estereótipo (mais comum)
@Component       // genérico — qualquer componente
@Service         // camada de serviço/regras de negócio
@Repository      // camada de acesso a dados
@Controller      // camada de controle HTTP
@RestController  // @Controller + @ResponseBody

// Via método @Bean em classe @Configuration
@Configuration
public class AppConfig {
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
            .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
    }
}
```

### Escopos de Beans

| Escopo | Comportamento | Padrão? |
|--------|--------------|---------|
| `singleton` | Uma única instância por contêiner | ✅ Sim |
| `prototype` | Nova instância a cada injeção | ❌ |
| `request` | Uma instância por requisição HTTP | ❌ |
| `session` | Uma instância por sessão HTTP | ❌ |

```java
@Service
@Scope("prototype")  // nova instância a cada uso
public class ProcessadorArquivo { ... }
```

---

## 2.5 O Ecossistema Spring

O Spring não é um único framework — é uma família de projetos:

```
╔══════════════════════════════════════════════════════╗
║                  Spring Ecosystem                    ║
╠══════════════════════════════════════════════════════╣
║  Spring Framework  → Core container, AOP, MVC        ║
║  Spring Boot       → Auto-configuração, starters     ║
║  Spring Data       → JPA, MongoDB, Redis...           ║
║  Spring Security   → Autenticação e autorização       ║
║  Spring Cloud      → Microsserviços, config server    ║
║  Spring Batch      → Processamento em lote            ║
║  Spring WebFlux    → Programação reativa              ║
╚══════════════════════════════════════════════════════╝
```

Neste curso usaremos:
- **Spring Boot** — base de tudo
- **Spring Web (MVC)** — camada REST
- **Spring Data JPA** — persistência
- **Spring Validation** — validação de dados
- **Spring Security** — autenticação básica

---

## 2.6 Spring Boot — O que Muda?

Spring Boot surgiu em 2014 para resolver o problema da **configuração excessiva** do Spring clássico.

| Característica | Spring (sem Boot) | Spring Boot |
|----------------|-------------------|-------------|
| Configuração | Centenas de linhas XML ou Java | Zero ou quase zero |
| Servidor web | Configurar Tomcat externo manualmente | Tomcat embutido, start em 1 linha |
| Dependências | Resolver versões manualmente (conflitos!) | Starters gerenciam versões |
| Deploy | Arquivo WAR → servidor de aplicação | JAR executável — `java -jar app.jar` |

### Como o Spring Boot funciona

**Auto-configuração:** o Boot detecta o que está no classpath e configura automaticamente.

```
Tem spring-data-jpa no classpath?
  → Configura DataSource, EntityManager, TransactionManager automaticamente

Tem spring-web no classpath?
  → Configura DispatcherServlet, MappingHandlerAdapter, Tomcat embutido

Tem spring-security no classpath?
  → Configura autenticação básica com senha gerada
```

**Starters:** dependências pré-empacotadas que trazem tudo que você precisa:

```xml
<!-- Um starter traz TODAS as dependências necessárias -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
    <!-- inclui: spring-web, spring-webmvc, tomcat-embed, jackson, ... -->
</dependency>
```

### application.properties — Configuração Central

```properties
# Servidor
server.port=8080

# Banco de dados
spring.datasource.url=jdbc:mysql://localhost:3306/meubanco
spring.datasource.username=root
spring.datasource.password=senha

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

# Log
logging.level.com.meuprojeto=DEBUG
```

---

## 2.7 Anotações Fundamentais do Spring Boot

### Estrutura do projeto

```java
// Ponto de entrada da aplicação
@SpringBootApplication  // = @Configuration + @EnableAutoConfiguration + @ComponentScan
public class MinhaAplicacaoApplication {
    public static void main(String[] args) {
        SpringApplication.run(MinhaAplicacaoApplication.class, args);
    }
}
```

### Camada Web

```java
@RestController              // marca como controller REST
@RequestMapping("/produtos") // URL base do controller
public class ProdutoController {

    @GetMapping("/{id}")                     // GET /produtos/{id}
    public ResponseEntity<Produto> buscar(@PathVariable Long id) { ... }

    @PostMapping                             // POST /produtos
    public ResponseEntity<Produto> criar(@RequestBody Produto produto) { ... }

    @PutMapping("/{id}")                     // PUT /produtos/{id}
    public ResponseEntity<Produto> atualizar(@PathVariable Long id,
                                             @RequestBody Produto produto) { ... }

    @DeleteMapping("/{id}")                  // DELETE /produtos/{id}
    public ResponseEntity<Void> remover(@PathVariable Long id) { ... }
}
```

### Camada de Serviço

```java
@Service  // indica que é um serviço de negócio
public class ProdutoService {

    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = repository;  // injeção por construtor
    }
}
```

### Camada de Dados

```java
@Repository  // indica que é um repositório de dados
public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    // Spring Data gera a implementação automaticamente!
}
```

### Entidade JPA

```java
@Entity                   // classe mapeada para tabela
@Table(name = "produtos") // nome da tabela (opcional se nome da classe = nome da tabela)
public class Produto {

    @Id                               // chave primária
    @GeneratedValue(strategy = GenerationType.IDENTITY)  // auto-increment
    private Long id;

    @Column(nullable = false, length = 100)  // configuração da coluna
    private String nome;

    @Column(nullable = false)
    private BigDecimal preco;
}
```

---

## 2.8 Fluxo de uma Requisição no Spring Boot

```
Requisição HTTP
      │
      ▼
DispatcherServlet (Spring MVC)
      │
      ▼
HandlerMapping → identifica qual @Controller e método chamar
      │
      ▼
@RestController → recebe os parâmetros (@PathVariable, @RequestBody)
      │
      ▼
@Service → executa regras de negócio
      │
      ▼
@Repository → acessa o banco via JPA
      │
      ▼
Banco de Dados (MySQL)
      │
      ▼ (volta o mesmo caminho)
      │
      ▼
Resposta HTTP com JSON
```

---

## 📝 Exercícios

### Exercício 2.1 — Compreensão do IoC
Explique com suas próprias palavras:
- O que é Inversão de Controle? Por que "inversão"?
- Por que a injeção por construtor é preferida?
- O que acontece se uma dependência não puder ser encontrada no contêiner?

### Exercício 2.2 — Identificando Anotações
Para cada trecho de código, identifique o que a anotação faz:
```java
@SpringBootApplication
@RestController
@Service
@Repository
@Autowired
@GetMapping("/produtos")
@PathVariable
@RequestBody
@Entity
@Id
@GeneratedValue
```

### Exercício 2.3 — Starters do Spring Boot
Pesquise quais dependências estão incluídas nos starters:
- `spring-boot-starter-web`
- `spring-boot-starter-data-jpa`
- `spring-boot-starter-validation`
- `spring-boot-starter-security`

### Exercício 2.4 — Fluxo de uma Requisição
Desenhe (no papel ou em texto) o fluxo completo de:
`GET /clientes/42` →  retorna o cliente com ID 42 do banco de dados

Inclua todas as camadas e qual componente do Spring atua em cada etapa.

---

## 🔗 Navegação

⬅️ [Módulo 01 — Fundamentos da Web](../01-fundamentos-web/README.md) | ➡️ [Módulo 03 — Primeiro Projeto](../03-primeiro-projeto/README.md)
