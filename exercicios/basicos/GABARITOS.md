# Exercícios Básicos e Gabaritos (Módulos 01–05)

> ⚠️ Tente resolver por conta própria antes de consultar o gabarito!

---

## Módulo 01 — Fundamentos Web

### Exercício 1.1 — Identificando Métodos HTTP

Para cada operação abaixo, indique o método HTTP correto e o status de resposta esperado:

| Operação | Método | Status esperado |
|----------|--------|-----------------|
| Buscar lista de produtos | ? | ? |
| Criar um novo pedido | ? | ? |
| Atualizar o endereço completo de um cliente | ? | ? |
| Remover um produto do catálogo | ? | ? |
| Atualizar apenas o email de um usuário | ? | ? |

**Gabarito:**

| Operação | Método | Status esperado |
|----------|--------|-----------------|
| Buscar lista de produtos | GET | 200 OK |
| Criar um novo pedido | POST | 201 Created |
| Atualizar o endereço completo de um cliente | PUT | 200 OK |
| Remover um produto do catálogo | DELETE | 204 No Content |
| Atualizar apenas o email de um usuário | PATCH | 200 OK |

---

### Exercício 1.2 — Projetando URLs REST

Projete as URLs para um sistema de biblioteca com livros, autores e empréstimos.

**Operações:**
- Listar todos os livros
- Buscar livro por ID
- Criar livro
- Listar todos os livros de um autor
- Criar empréstimo para um usuário
- Devolver um livro (atualizar status do empréstimo)

**Gabarito:**

```
GET    /livros                          → Listar todos
GET    /livros/{id}                     → Buscar por ID
POST   /livros                          → Criar livro
GET    /autores/{id}/livros             → Livros de um autor
POST   /usuarios/{id}/emprestimos       → Criar empréstimo
PATCH  /emprestimos/{id}/devolucao      → Registrar devolução
```

---

## Módulo 03 — Primeiro Projeto

### Exercício 3.1 — Controller de Saúde Completo

Crie um endpoint `GET /actuator/info` que retorne informações da aplicação:

**Gabarito:**

```java
@RestController
@RequestMapping("/actuator")
public class InfoController {

    @Value("${spring.application.name:minha-api}")
    private String appName;

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("app", appName);
        info.put("versao", "1.0.0");
        info.put("status", "UP");
        info.put("timestamp", LocalDateTime.now().toString());
        info.put("java", System.getProperty("java.version"));
        return ResponseEntity.ok(info);
    }

    @GetMapping("/saude")
    public ResponseEntity<Map<String, String>> saude() {
        return ResponseEntity.ok(Map.of("status", "UP", "mensagem", "API funcionando normalmente."));
    }
}
```

---

## Módulo 04 — REST CRUD Completo

### Exercício 4.1 — CRUD de Produtos

Implemente o CRUD completo para a entidade `Produto`:

**Gabarito:**

```java
// Entidade
@Entity
@Table(name = "produtos")
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(length = 500)
    private String descricao;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @Column(nullable = false)
    private Integer estoque;

    @Column(nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", updatable = false)
    private LocalDateTime criadoEm;

    @PrePersist
    private void prePersist() { criadoEm = LocalDateTime.now(); }

    // getters, setters
}

// DTOs
public record ProdutoRequest(
    String nome,
    String descricao,
    BigDecimal preco,
    Integer estoque
) {}

public record ProdutoResponse(
    Long id,
    String nome,
    String descricao,
    BigDecimal preco,
    Integer estoque,
    Boolean ativo,
    LocalDateTime criadoEm
) {}

// Repository
public interface ProdutoRepository extends JpaRepository<Produto, Long> {
    List<Produto> findByAtivoTrue();
    List<Produto> findByNomeContainingIgnoreCase(String nome);
}

// Service
@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository repository;

    public List<ProdutoResponse> listarAtivos() {
        return repository.findByAtivoTrue().stream()
            .map(this::toResponse)
            .toList();
    }

    public ProdutoResponse buscar(Long id) {
        return repository.findById(id)
            .map(this::toResponse)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + id));
    }

    public ProdutoResponse criar(ProdutoRequest request) {
        Produto produto = new Produto();
        produto.setNome(request.nome());
        produto.setDescricao(request.descricao());
        produto.setPreco(request.preco());
        produto.setEstoque(request.estoque());
        return toResponse(repository.save(produto));
    }

    public ProdutoResponse atualizar(Long id, ProdutoRequest request) {
        Produto produto = repository.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado: " + id));
        produto.setNome(request.nome());
        produto.setDescricao(request.descricao());
        produto.setPreco(request.preco());
        produto.setEstoque(request.estoque());
        return toResponse(repository.save(produto));
    }

    public void remover(Long id) {
        if (!repository.existsById(id))
            throw new RecursoNaoEncontradoException("Produto não encontrado: " + id);
        repository.deleteById(id);
    }

    private ProdutoResponse toResponse(Produto p) {
        return new ProdutoResponse(
            p.getId(), p.getNome(), p.getDescricao(),
            p.getPreco(), p.getEstoque(), p.getAtivo(), p.getCriadoEm()
        );
    }
}

// Controller
@RestController
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutoController {

    private final ProdutoService service;

    @GetMapping
    public ResponseEntity<List<ProdutoResponse>> listar() {
        return ResponseEntity.ok(service.listarAtivos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProdutoResponse> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @PostMapping
    public ResponseEntity<ProdutoResponse> criar(
            @Valid @RequestBody ProdutoRequest request,
            UriComponentsBuilder uriBuilder) {
        ProdutoResponse response = service.criar(request);
        URI location = uriBuilder.path("/produtos/{id}").buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProdutoResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProdutoRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable Long id) {
        service.remover(id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## Módulo 05 — Validação e Exceções

### Exercício 5.1 — GlobalExceptionHandler Completo

**Gabarito:**

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponse> handleValidacao(
            MethodArgumentNotValidException ex, HttpServletRequest request) {

        List<CampoErro> campos = ex.getBindingResult().getFieldErrors().stream()
            .map(fe -> new CampoErro(fe.getField(), fe.getDefaultMessage()))
            .toList();

        ErroResponse erro = new ErroResponse(
            LocalDateTime.now(),
            HttpStatus.UNPROCESSABLE_ENTITY.value(),
            "Dados inválidos",
            "Verifique os campos abaixo",
            request.getRequestURI(),
            campos
        );

        return ResponseEntity.unprocessableEntity().body(erro);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> handleNaoEncontrado(
            RecursoNaoEncontradoException ex, HttpServletRequest request) {

        ErroResponse erro = new ErroResponse(
            LocalDateTime.now(),
            HttpStatus.NOT_FOUND.value(),
            "Recurso não encontrado",
            ex.getMessage(),
            request.getRequestURI(),
            null
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(erro);
    }

    @ExceptionHandler(RegraDeNegocioException.class)
    public ResponseEntity<ErroResponse> handleNegocio(
            RegraDeNegocioException ex, HttpServletRequest request) {

        ErroResponse erro = new ErroResponse(
            LocalDateTime.now(),
            HttpStatus.BAD_REQUEST.value(),
            "Violação de regra de negócio",
            ex.getMessage(),
            request.getRequestURI(),
            null
        );

        return ResponseEntity.badRequest().body(erro);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponse> handleConflito(
            DataIntegrityViolationException ex, HttpServletRequest request) {

        ErroResponse erro = new ErroResponse(
            LocalDateTime.now(),
            HttpStatus.CONFLICT.value(),
            "Conflito de dados",
            "Registro duplicado ou violação de chave única.",
            request.getRequestURI(),
            null
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(erro);
    }
}

// Classes auxiliares
public record ErroResponse(
    LocalDateTime timestamp,
    int status,
    String erro,
    String mensagem,
    String path,
    List<CampoErro> campos
) {}

public record CampoErro(String campo, String mensagem) {}

// Exceções customizadas
public class RecursoNaoEncontradoException extends RuntimeException {
    public RecursoNaoEncontradoException(String msg) { super(msg); }
}

public class RegraDeNegocioException extends RuntimeException {
    public RegraDeNegocioException(String msg) { super(msg); }
}
```
