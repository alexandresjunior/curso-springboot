# Módulo 06 — Relacionamentos JPA e Integração ViaCEP

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Mapear relacionamentos `@OneToOne`, `@OneToMany`, `@ManyToOne` e `@ManyToMany`
- Configurar cascades e estratégias de fetch (EAGER vs LAZY)
- Evitar o problema N+1 com `@EntityGraph` e `JOIN FETCH`
- Integrar a API ViaCEP usando `RestTemplate`
- Popular endereços automaticamente a partir de um CEP

---

## 6.1 Tipos de Relacionamento JPA

| Relacionamento | Exemplo | Cardinalidade |
|---------------|---------|---------------|
| `@OneToOne` | Cliente → Perfil | 1 para 1 |
| `@ManyToOne` | Pedido → Cliente | N para 1 |
| `@OneToMany` | Cliente → Pedidos | 1 para N |
| `@ManyToMany` | Produto ↔ Categoria | N para N |

---

## 6.2 @OneToOne — Cliente e Endereço

```java
// model/Endereco.java
@Entity
@Table(name = "enderecos")
public class Endereco {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 9)
    private String cep;           // "01310-100"

    @Column(length = 200)
    private String logradouro;

    @Column(length = 10)
    private String numero;

    @Column(length = 100)
    private String complemento;

    @Column(length = 100)
    private String bairro;

    @Column(length = 100)
    private String cidade;

    @Column(length = 2)
    private String uf;

    @OneToOne(mappedBy = "endereco")  // lado "dono" está em Cliente
    private Cliente cliente;

    // construtores, getters, setters...
}
```

```java
// Em Cliente.java — adicionar:
@OneToOne(cascade = CascadeType.ALL, fetch = FetchType.LAZY)
@JoinColumn(name = "endereco_id")  // cria coluna FK na tabela clientes
private Endereco endereco;
```

---

## 6.3 @OneToMany e @ManyToOne — Cliente e Pedidos

```java
// model/Pedido.java
@Entity
@Table(name = "pedidos")
public class Pedido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)      // N pedidos → 1 cliente
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusPedido status = StatusPedido.PENDENTE;

    @Column(name = "valor_total", precision = 10, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "criado_em", updatable = false)
    private LocalDateTime criadoEm;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ItemPedido> itens = new ArrayList<>();

    @PrePersist
    protected void onCreate() { criadoEm = LocalDateTime.now(); }

    public void adicionarItem(ItemPedido item) {
        item.setPedido(this);
        itens.add(item);
        recalcularTotal();
    }

    public void recalcularTotal() {
        valorTotal = itens.stream()
            .map(i -> i.getPrecoUnitario().multiply(BigDecimal.valueOf(i.getQuantidade())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // getters, setters...
}
```

```java
// Em Cliente.java — adicionar:
@OneToMany(mappedBy = "cliente", fetch = FetchType.LAZY)
private List<Pedido> pedidos = new ArrayList<>();
```

```java
// Enum de status
public enum StatusPedido {
    PENDENTE, CONFIRMADO, EM_PREPARO, ENVIADO, ENTREGUE, CANCELADO
}
```

---

## 6.4 @ManyToMany — Produto e Categoria

```java
// model/Categoria.java
@Entity
@Table(name = "categorias")
public class Categoria {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String nome;

    @ManyToMany(mappedBy = "categorias")  // lado inverso
    private List<Produto> produtos = new ArrayList<>();
}

// model/Produto.java — adicionar:
@ManyToMany(fetch = FetchType.LAZY)
@JoinTable(
    name = "produto_categoria",             // tabela intermediária
    joinColumns = @JoinColumn(name = "produto_id"),
    inverseJoinColumns = @JoinColumn(name = "categoria_id")
)
private List<Categoria> categorias = new ArrayList<>();
```

---

## 6.5 Fetch: LAZY vs EAGER

| Estratégia | Quando carrega | Recomendado para |
|------------|---------------|-----------------|
| `LAZY` | Quando o campo é acessado | ✅ `@OneToMany`, `@ManyToMany` |
| `EAGER` | Sempre, junto com a entidade pai | ⚠️ `@ManyToOne`, `@OneToOne` |

```java
// ❌ Problema N+1 — 1 query para clientes + N queries para pedidos
List<Cliente> clientes = repository.findAll();
clientes.forEach(c -> c.getPedidos().size());  // N queries!

// ✅ Solução — JOIN FETCH na query
@Query("SELECT c FROM Cliente c LEFT JOIN FETCH c.pedidos WHERE c.ativo = true")
List<Cliente> findAllComPedidos();

// ✅ Solução — @EntityGraph
@EntityGraph(attributePaths = {"pedidos", "endereco"})
List<Cliente> findByAtivoTrue();
```

---

## 6.6 Integração com ViaCEP via RestTemplate

```java
// dto/ViaCepResponse.java
public class ViaCepResponse {
    private String cep;
    private String logradouro;
    private String complemento;
    private String bairro;
    private String localidade;
    private String uf;
    private boolean erro;  // true quando CEP não existe

    // getters/setters...
}
```

```java
// config/RestTemplateConfig.java
@Configuration
public class RestTemplateConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
```

```java
// service/ViaCepService.java
@Service
public class ViaCepService {

    private static final String VIA_CEP_URL = "https://viacep.com.br/ws/{cep}/json/";

    private final RestTemplate restTemplate;

    public ViaCepService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Endereco buscarEnderecoPorCep(String cep) {
        String cepLimpo = cep.replaceAll("[^0-9]", "");

        if (cepLimpo.length() != 8) {
            throw new CepInvalidoException("CEP deve ter 8 dígitos: " + cep);
        }

        try {
            ViaCepResponse response = restTemplate.getForObject(
                VIA_CEP_URL, ViaCepResponse.class, cepLimpo
            );

            if (response == null || response.isErro()) {
                throw new CepNaoEncontradoException(cep);
            }

            Endereco endereco = new Endereco();
            endereco.setCep(response.getCep());
            endereco.setLogradouro(response.getLogradouro());
            endereco.setBairro(response.getBairro());
            endereco.setCidade(response.getLocalidade());
            endereco.setUf(response.getUf());
            return endereco;

        } catch (HttpClientErrorException.NotFound e) {
            throw new CepNaoEncontradoException(cep);
        }
    }
}
```

### Usando o ViaCepService no ClienteService

```java
// Em ClienteService — criando cliente com endereço via CEP:
@Transactional
public ClienteResponse criar(ClienteRequest request) {
    if (repository.existsByEmail(request.getEmail())) {
        throw new EmailJaCadastradoException(request.getEmail());
    }

    Cliente cliente = mapearDtoParaEntidade(request);

    // Se vier CEP, busca endereço automaticamente
    if (request.getCep() != null && !request.getCep().isBlank()) {
        Endereco endereco = viaCepService.buscarEnderecoPorCep(request.getCep());
        endereco.setNumero(request.getNumeroEndereco());
        endereco.setComplemento(request.getComplementoEndereco());
        cliente.setEndereco(endereco);
    }

    return ClienteResponse.de(repository.save(cliente));
}
```

### Endpoint dedicado de busca por CEP

```java
// controller/EnderecoController.java
@RestController
@RequestMapping("/api/enderecos")
public class EnderecoController {

    private final ViaCepService viaCepService;

    public EnderecoController(ViaCepService viaCepService) {
        this.viaCepService = viaCepService;
    }

    @GetMapping("/cep/{cep}")
    public ResponseEntity<Endereco> buscarPorCep(@PathVariable String cep) {
        Endereco endereco = viaCepService.buscarEnderecoPorCep(cep);
        return ResponseEntity.ok(endereco);
    }
}
```

**Teste no Postman:**
```
GET http://localhost:8080/api/enderecos/cep/01310-100
```

---

## 6.7 Cascade Types — Controle de Propagação

| CascadeType | Propaga | Quando usar |
|-------------|---------|-------------|
| `PERSIST` | `save()` | Ao salvar o pai, salva os filhos |
| `MERGE` | `merge()` | Ao atualizar o pai, atualiza os filhos |
| `REMOVE` | `delete()` | Ao deletar o pai, deleta os filhos |
| `ALL` | Tudo acima | Relacionamentos onde o filho não existe sem o pai |
| `DETACH` | `detach()` | Raro |
| `REFRESH` | `refresh()` | Raro |

```java
// Pedido dono dos itens — ALL faz sentido
@OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
private List<ItemPedido> itens;
// orphanRemoval = true: item removido da lista é deletado do banco!

// Cliente não controla os pedidos com cascade
@OneToMany(mappedBy = "cliente")  // sem cascade = só leitura do pai
private List<Pedido> pedidos;
```

---

## 📝 Exercícios

### Exercício 6.1 — ItemPedido
Crie a entidade `ItemPedido` com: pedido (ManyToOne), produto (ManyToOne), quantidade, precoUnitario, subtotal. Implemente `calcularSubtotal()` com `@PrePersist`.

### Exercício 6.2 — CRUD de Pedidos
Crie `PedidoController` com:
- `POST /api/clientes/{clienteId}/pedidos` — cria pedido para o cliente
- `GET /api/clientes/{clienteId}/pedidos` — lista pedidos do cliente
- `GET /api/pedidos/{id}` — detalhes do pedido com itens
- `PATCH /api/pedidos/{id}/confirmar` — muda status para CONFIRMADO

### Exercício 6.3 — Busca por CEP com Cache Simples
Crie um `Map<String, Endereco>` como cache em memória no `ViaCepService` para evitar chamar a API ViaCEP repetidamente para o mesmo CEP.

### Exercício 6.4 — Desafio: Tag de Produto
Implemente uma entidade `Tag` (id, nome) com relacionamento `@ManyToMany` com `Produto`. Crie endpoints para: adicionar tag a produto, remover tag de produto, listar produtos por tag.

---

## 🔗 Navegação

⬅️ [Módulo 05 — Validação e Exceções](../05-validacao-excecoes/README.md) | ➡️ [Módulo 07 — Consultas Avançadas](../07-consultas-avancadas/README.md)
