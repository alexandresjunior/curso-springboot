# Módulo 07 — Consultas Avançadas e Paginação

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Usar query methods derivados do nome do método no Spring Data
- Escrever queries JPQL customizadas com `@Query`
- Implementar paginação e ordenação com `Pageable`
- Usar Specifications para filtros dinâmicos
- Implementar busca com múltiplos filtros opcionais
- Usar projeções para consultas otimizadas

---

## 7.1 Query Methods — Métodos pelo Nome

O Spring Data JPA gera queries automaticamente pelo nome do método:

```java
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // WHERE email = ?
    Optional<Cliente> findByEmail(String email);

    // WHERE nome LIKE '%?%' (case insensitive)
    List<Cliente> findByNomeContainingIgnoreCase(String nome);

    // WHERE ativo = true
    List<Cliente> findByAtivoTrue();

    // WHERE ativo = false
    List<Cliente> findByAtivoFalse();

    // WHERE ativo = ? AND nome LIKE '%?%'
    List<Cliente> findByAtivoAndNomeContainingIgnoreCase(boolean ativo, String nome);

    // WHERE data_nascimento BETWEEN ? AND ?
    List<Cliente> findByDataNascimentoBetween(LocalDate inicio, LocalDate fim);

    // WHERE data_nascimento < ?
    List<Cliente> findByDataNascimentoBefore(LocalDate data);

    // ORDER BY nome ASC
    List<Cliente> findByAtivoTrueOrderByNomeAsc();

    // Conta registros
    long countByAtivoTrue();

    // Verifica existência
    boolean existsByEmail(String email);
    boolean existsByCpf(String cpf);

    // Deleta pelo campo
    void deleteByAtivoFalse();
}
```

### Palavras-chave para query methods

| Palavra-chave | Exemplo | SQL Gerado |
|---------------|---------|-----------|
| `findBy` | `findByNome` | `WHERE nome = ?` |
| `And` | `findByNomeAndEmail` | `WHERE nome = ? AND email = ?` |
| `Or` | `findByNomeOrEmail` | `WHERE nome = ? OR email = ?` |
| `Containing` | `findByNomeContaining` | `WHERE nome LIKE '%?%'` |
| `StartingWith` | `findByNomeStartingWith` | `WHERE nome LIKE '?%'` |
| `EndingWith` | `findByNomeEndingWith` | `WHERE nome LIKE '%?'` |
| `Between` | `findByIdadeBetween` | `WHERE idade BETWEEN ? AND ?` |
| `LessThan` | `findByPrecoLessThan` | `WHERE preco < ?` |
| `GreaterThan` | `findByPrecoGreaterThan` | `WHERE preco > ?` |
| `IsNull` | `findByCpfIsNull` | `WHERE cpf IS NULL` |
| `In` | `findByStatusIn` | `WHERE status IN (...)` |
| `OrderBy` | `findByAtivoOrderByNome` | `ORDER BY nome` |

---

## 7.2 @Query — JPQL Customizado

Quando query methods não são suficientes:

```java
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // JPQL — usa nomes de classes e campos Java, não tabelas e colunas
    @Query("SELECT c FROM Cliente c WHERE c.ativo = true ORDER BY c.nome")
    List<Cliente> findTodosAtivos();

    // Com parâmetros posicionais (?1, ?2)
    @Query("SELECT c FROM Cliente c WHERE c.nome LIKE %?1% AND c.ativo = ?2")
    List<Cliente> buscarPorNomeEAtivo(String nome, boolean ativo);

    // Com parâmetros nomeados (:nome)
    @Query("SELECT c FROM Cliente c WHERE c.email = :email")
    Optional<Cliente> findByEmailQuery(@Param("email") String email);

    // JOIN FETCH para evitar N+1
    @Query("SELECT c FROM Cliente c LEFT JOIN FETCH c.pedidos WHERE c.id = :id")
    Optional<Cliente> findByIdComPedidos(@Param("id") Long id);

    // Projeção — busca apenas campos necessários
    @Query("SELECT c.id, c.nome, c.email FROM Cliente c WHERE c.ativo = true")
    List<Object[]> findProjecaoAtivos();

    // SQL nativo (quando JPQL não é suficiente)
    @Query(value = "SELECT * FROM clientes WHERE MONTH(data_nascimento) = :mes",
           nativeQuery = true)
    List<Cliente> findAniversariantesDoMes(@Param("mes") int mes);

    // Modificação com @Modifying
    @Modifying
    @Query("UPDATE Cliente c SET c.ativo = false WHERE c.criadoEm < :data")
    int inativarAntigos(@Param("data") LocalDateTime data);
}
```

---

## 7.3 Paginação com Pageable

A paginação é essencial para APIs com grandes volumes de dados.

### No Repository

```java
// JpaRepository já suporta Pageable em qualquer método!
Page<Cliente> findByAtivoTrue(Pageable pageable);
Page<Cliente> findByNomeContainingIgnoreCase(String nome, Pageable pageable);
```

### No Service

```java
@Service
public class ClienteService {

    public Page<ClienteResponse> listarPaginado(
            String nome, Boolean ativo, int pagina, int tamanho, String ordenarPor) {

        Pageable pageable = PageRequest.of(
            pagina,    // página atual (0-based)
            tamanho,   // itens por página
            Sort.by(Sort.Direction.ASC, ordenarPor)
        );

        Page<Cliente> pagClientes;

        if (nome != null && !nome.isBlank()) {
            pagClientes = repository.findByNomeContainingIgnoreCase(nome, pageable);
        } else if (ativo != null) {
            pagClientes = repository.findByAtivo(ativo, pageable);
        } else {
            pagClientes = repository.findAll(pageable);
        }

        return pagClientes.map(ClienteResponse::de);
    }
}
```

### No Controller

```java
@GetMapping
public ResponseEntity<Page<ClienteResponse>> listar(
        @RequestParam(required = false) String nome,
        @RequestParam(required = false) Boolean ativo,
        @RequestParam(defaultValue = "0") int pagina,
        @RequestParam(defaultValue = "10") int tamanho,
        @RequestParam(defaultValue = "nome") String ordenarPor) {

    Page<ClienteResponse> resultado = service.listarPaginado(
        nome, ativo, pagina, tamanho, ordenarPor
    );
    return ResponseEntity.ok(resultado);
}
```

### Resposta com paginação

```json
GET /api/clientes?nome=ana&pagina=0&tamanho=5&ordenarPor=nome

{
  "content": [
    { "id": 1, "nome": "Ana Costa", "email": "ana@email.com" },
    { "id": 7, "nome": "Ana Lima", "email": "lima@email.com" }
  ],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 5,
    "sort": { "sorted": true }
  },
  "totalElements": 12,
  "totalPages": 3,
  "first": true,
  "last": false,
  "numberOfElements": 5
}
```

---

## 7.4 Specifications — Filtros Dinâmicos

Para filtros complexos onde qualquer combinação de parâmetros é possível:

```java
// specification/ClienteSpecification.java
public class ClienteSpecification {

    public static Specification<Cliente> comNome(String nome) {
        return (root, query, cb) -> nome == null || nome.isBlank()
            ? cb.conjunction()  // sem filtro (1=1)
            : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<Cliente> comEmail(String email) {
        return (root, query, cb) -> email == null || email.isBlank()
            ? cb.conjunction()
            : cb.equal(root.get("email"), email);
    }

    public static Specification<Cliente> ativo(Boolean ativo) {
        return (root, query, cb) -> ativo == null
            ? cb.conjunction()
            : cb.equal(root.get("ativo"), ativo);
    }

    public static Specification<Cliente> nascidoApos(LocalDate data) {
        return (root, query, cb) -> data == null
            ? cb.conjunction()
            : cb.greaterThanOrEqualTo(root.get("dataNascimento"), data);
    }
}
```

```java
// ClienteRepository deve estender JpaSpecificationExecutor:
public interface ClienteRepository extends JpaRepository<Cliente, Long>,
        JpaSpecificationExecutor<Cliente> { ... }
```

```java
// No Service — combinando specifications dinamicamente:
public Page<ClienteResponse> buscarComFiltros(
        String nome, String email, Boolean ativo, LocalDate nascidoApos, Pageable pageable) {

    Specification<Cliente> spec = Specification
        .where(ClienteSpecification.comNome(nome))
        .and(ClienteSpecification.comEmail(email))
        .and(ClienteSpecification.ativo(ativo))
        .and(ClienteSpecification.nascidoApos(nascidoApos));

    return repository.findAll(spec, pageable).map(ClienteResponse::de);
}
```

---

## 7.5 Projeções — Buscar Apenas o Necessário

Para evitar trazer colunas desnecessárias do banco:

```java
// Projeção via interface
public interface ClienteResumo {
    Long getId();
    String getNome();
    String getEmail();
}

// No repository:
List<ClienteResumo> findAllProjectedBy();

// Projeção DTO com @Query
@Query("SELECT new com.seunome.clientesapi.dto.ClienteResumoDTO(c.id, c.nome, c.email) " +
       "FROM Cliente c WHERE c.ativo = true")
List<ClienteResumoDTO> findResumosAtivos();
```

---

## 📝 Exercícios

### Exercício 7.1 — Query Methods para Produto
No `ProdutoRepository`, adicione:
- Busca por nome (parcial, case-insensitive)
- Produtos com preço entre X e Y
- Produtos por categoria com estoque > 0
- Contagem por categoria

### Exercício 7.2 — Paginação em Todos os Endpoints de Lista
Adicione paginação e ordenação dinâmica a `GET /api/clientes` e `GET /api/produtos`.

### Exercício 7.3 — Relatório de Pedidos
Crie um endpoint `GET /api/relatorios/pedidos` que retorne:
- Total de pedidos por status
- Valor total por mês (últimos 6 meses)
- Top 5 clientes por valor de compras

Implemente com `@Query` nativo ou JPQL.

### Exercício 7.4 — Desafio: Busca Avançada com Specification
Implemente `GET /api/produtos/busca` com os filtros opcionais:
- `nome` (parcial)
- `categoriaId`
- `precoMin` e `precoMax`
- `comEstoque` (boolean)
- Paginação e ordenação

---

## 🔗 Navegação

⬅️ [Módulo 06 — Relacionamentos](../06-relacionamentos/README.md) | ➡️ [Módulo 08 — Swagger / OpenAPI](../08-swagger-documentacao/README.md)
