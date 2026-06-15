# Módulo 04 — CRUD REST Completo

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Criar uma entidade JPA mapeada para o banco de dados
- Implementar as 4 camadas: Controller → Service → Repository → Model
- Usar DTOs para separar a representação interna da externa
- Implementar CRUD completo (GET, POST, PUT, PATCH, DELETE)
- Retornar ResponseEntity com status codes corretos
- Estruturar pacotes de forma profissional

---

## 4.1 A Entidade Cliente

```java
// src/main/java/com/seunome/clientesapi/model/Cliente.java
package com.seunome.clientesapi.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "clientes")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nome;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 14)
    private String cpf;

    @Column(length = 20)
    private String telefone;

    @Column(name = "data_nascimento")
    private LocalDate dataNascimento;

    @Column(nullable = false)
    private Boolean ativo = true;

    @Column(name = "criado_em", updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "atualizado_em")
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        criadoEm = LocalDateTime.now();
        atualizadoEm = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        atualizadoEm = LocalDateTime.now();
    }

    // Construtores
    public Cliente() {}

    public Cliente(String nome, String email) {
        this.nome = nome;
        this.email = email;
    }

    // Getters e Setters
    public Long getId() { return id; }
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate dataNascimento) { this.dataNascimento = dataNascimento; }
    public Boolean getAtivo() { return ativo; }
    public void setAtivo(Boolean ativo) { this.ativo = ativo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
    public LocalDateTime getAtualizadoEm() { return atualizadoEm; }
}
```

---

## 4.2 DTOs — Data Transfer Objects

DTOs separam o modelo interno da API do modelo externo (o que o cliente vê).

### Por que usar DTOs?

| Sem DTO | Com DTO |
|---------|---------|
| Expõe campos internos (criadoEm, senhas hash) | Controle total do que é exposto |
| Validação misturada com entidade | Validação isolada no DTO |
| Mudança no banco quebra contrato da API | Contrato da API estável |
| Acoplamento cliente-banco | Desacoplamento completo |

### ClienteRequest — dados que o cliente envia

```java
// src/main/java/com/seunome/clientesapi/dto/ClienteRequest.java
package com.seunome.clientesapi.dto;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.br.CPF;
import java.time.LocalDate;

public class ClienteRequest {

    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 2, max = 100, message = "Nome deve ter entre 2 e 100 caracteres")
    private String nome;

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "E-mail inválido")
    private String email;

    @CPF(message = "CPF inválido")
    private String cpf;

    @Pattern(regexp = "\\(\\d{2}\\) \\d{4,5}-\\d{4}",
             message = "Telefone deve seguir o padrão (DD) XXXXX-XXXX")
    private String telefone;

    @Past(message = "Data de nascimento deve ser no passado")
    private LocalDate dataNascimento;

    // Getters e Setters
    public String getNome() { return nome; }
    public void setNome(String nome) { this.nome = nome; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getCpf() { return cpf; }
    public void setCpf(String cpf) { this.cpf = cpf; }
    public String getTelefone() { return telefone; }
    public void setTelefone(String telefone) { this.telefone = telefone; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public void setDataNascimento(LocalDate d) { this.dataNascimento = d; }
}
```

### ClienteResponse — dados que a API retorna

```java
// src/main/java/com/seunome/clientesapi/dto/ClienteResponse.java
package com.seunome.clientesapi.dto;

import com.seunome.clientesapi.model.Cliente;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ClienteResponse {

    private Long id;
    private String nome;
    private String email;
    private String cpf;
    private String telefone;
    private LocalDate dataNascimento;
    private Boolean ativo;
    private LocalDateTime criadoEm;

    // Factory method — converte Cliente → ClienteResponse
    public static ClienteResponse de(Cliente cliente) {
        ClienteResponse dto = new ClienteResponse();
        dto.id = cliente.getId();
        dto.nome = cliente.getNome();
        dto.email = cliente.getEmail();
        dto.cpf = cliente.getCpf();
        dto.telefone = cliente.getTelefone();
        dto.dataNascimento = cliente.getDataNascimento();
        dto.ativo = cliente.getAtivo();
        dto.criadoEm = cliente.getCriadoEm();
        return dto;
    }

    // Getters (apenas leitura na resposta)
    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getCpf() { return cpf; }
    public String getTelefone() { return telefone; }
    public LocalDate getDataNascimento() { return dataNascimento; }
    public Boolean getAtivo() { return ativo; }
    public LocalDateTime getCriadoEm() { return criadoEm; }
}
```

---

## 4.3 Repository — Acesso ao Banco

```java
// src/main/java/com/seunome/clientesapi/repository/ClienteRepository.java
package com.seunome.clientesapi.repository;

import com.seunome.clientesapi.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Spring Data gera as queries automaticamente pelo nome do método!
    Optional<Cliente> findByEmail(String email);
    List<Cliente> findByAtivoTrue();
    List<Cliente> findByNomeContainingIgnoreCase(String nome);
    boolean existsByEmail(String email);
    boolean existsByCpf(String cpf);
}
```

`JpaRepository<Cliente, Long>` já fornece gratuitamente:
- `save(entity)` — inserir ou atualizar
- `findById(id)` — buscar por ID
- `findAll()` — listar todos
- `deleteById(id)` — remover por ID
- `count()` — contar registros
- E muito mais...

---

## 4.4 Service — Regras de Negócio

```java
// src/main/java/com/seunome/clientesapi/service/ClienteService.java
package com.seunome.clientesapi.service;

import com.seunome.clientesapi.dto.ClienteRequest;
import com.seunome.clientesapi.dto.ClienteResponse;
import com.seunome.clientesapi.exception.ClienteNaoEncontradoException;
import com.seunome.clientesapi.exception.EmailJaCadastradoException;
import com.seunome.clientesapi.model.Cliente;
import com.seunome.clientesapi.repository.ClienteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ClienteService {

    private final ClienteRepository repository;

    public ClienteService(ClienteRepository repository) {
        this.repository = repository;
    }

    public List<ClienteResponse> listarTodos() {
        return repository.findAll()
                .stream()
                .map(ClienteResponse::de)
                .toList();
    }

    public ClienteResponse buscarPorId(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new ClienteNaoEncontradoException(id));
        return ClienteResponse.de(cliente);
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest request) {
        if (repository.existsByEmail(request.getEmail())) {
            throw new EmailJaCadastradoException(request.getEmail());
        }
        Cliente cliente = new Cliente();
        cliente.setNome(request.getNome());
        cliente.setEmail(request.getEmail());
        cliente.setCpf(request.getCpf());
        cliente.setTelefone(request.getTelefone());
        cliente.setDataNascimento(request.getDataNascimento());

        Cliente salvo = repository.save(cliente);
        return ClienteResponse.de(salvo);
    }

    @Transactional
    public ClienteResponse atualizar(Long id, ClienteRequest request) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new ClienteNaoEncontradoException(id));

        // Verifica se o novo email pertence a outro cliente
        if (!cliente.getEmail().equals(request.getEmail())
                && repository.existsByEmail(request.getEmail())) {
            throw new EmailJaCadastradoException(request.getEmail());
        }

        cliente.setNome(request.getNome());
        cliente.setEmail(request.getEmail());
        cliente.setCpf(request.getCpf());
        cliente.setTelefone(request.getTelefone());
        cliente.setDataNascimento(request.getDataNascimento());

        return ClienteResponse.de(repository.save(cliente));
    }

    @Transactional
    public void inativar(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new ClienteNaoEncontradoException(id));
        cliente.setAtivo(false);
        repository.save(cliente);
    }

    @Transactional
    public void deletar(Long id) {
        if (!repository.existsById(id)) {
            throw new ClienteNaoEncontradoException(id);
        }
        repository.deleteById(id);
    }
}
```

---

## 4.5 Controller — Camada HTTP

```java
// src/main/java/com/seunome/clientesapi/controller/ClienteController.java
package com.seunome.clientesapi.controller;

import com.seunome.clientesapi.dto.ClienteRequest;
import com.seunome.clientesapi.dto.ClienteResponse;
import com.seunome.clientesapi.service.ClienteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/clientes")
public class ClienteController {

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    // GET /api/clientes
    @GetMapping
    public ResponseEntity<List<ClienteResponse>> listarTodos() {
        return ResponseEntity.ok(service.listarTodos());
    }

    // GET /api/clientes/{id}
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    // POST /api/clientes
    @PostMapping
    public ResponseEntity<ClienteResponse> criar(@Valid @RequestBody ClienteRequest request) {
        ClienteResponse response = service.criar(request);

        // Boa prática: retornar 201 Created + Location header
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.getId())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    // PUT /api/clientes/{id}  — substitui o cliente inteiro
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    // PATCH /api/clientes/{id}/inativar  — operação específica
    @PatchMapping("/{id}/inativar")
    public ResponseEntity<Void> inativar(@PathVariable Long id) {
        service.inativar(id);
        return ResponseEntity.noContent().build();  // 204 No Content
    }

    // DELETE /api/clientes/{id}
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();  // 204 No Content
    }
}
```

---

## 4.6 Exceções Customizadas

```java
// exception/ClienteNaoEncontradoException.java
public class ClienteNaoEncontradoException extends RuntimeException {
    public ClienteNaoEncontradoException(Long id) {
        super("Cliente não encontrado com ID: " + id);
    }
}

// exception/EmailJaCadastradoException.java
public class EmailJaCadastradoException extends RuntimeException {
    public EmailJaCadastradoException(String email) {
        super("E-mail já cadastrado: " + email);
    }
}
```

---

## 4.7 Testando o CRUD com Postman

### Criar cliente (POST)
```
POST http://localhost:8080/api/clientes
Content-Type: application/json

{
  "nome": "Ana Silva",
  "email": "ana@email.com",
  "cpf": "123.456.789-09",
  "telefone": "(11) 99999-0001",
  "dataNascimento": "1995-03-15"
}
```
Resposta: `201 Created` + `Location: http://localhost:8080/api/clientes/1`

### Listar todos (GET)
```
GET http://localhost:8080/api/clientes
```
Resposta: `200 OK` + lista de clientes

### Buscar por ID (GET)
```
GET http://localhost:8080/api/clientes/1
```

### Atualizar (PUT)
```
PUT http://localhost:8080/api/clientes/1
Content-Type: application/json

{ "nome": "Ana Costa", "email": "ana.costa@email.com" }
```

### Inativar (PATCH)
```
PATCH http://localhost:8080/api/clientes/1/inativar
```

### Deletar (DELETE)
```
DELETE http://localhost:8080/api/clientes/1
```
Resposta: `204 No Content`

---

## 📝 Exercícios

### Exercício 4.1 — Entidade Produto
Crie o CRUD completo para `Produto` com:
- Entidade: `nome`, `descricao`, `preco`, `estoque`, `ativo`, `criadoEm`
- DTOs: `ProdutoRequest` e `ProdutoResponse`
- Repository com: `findByNomeContaining`, `findByPrecoLessThan`, `findByAtivoTrue`
- Service + Controller com todos os endpoints

### Exercício 4.2 — Busca por Nome
No `ClienteController`, adicione:
- `GET /api/clientes?nome=ana` — filtra clientes cujo nome contenha "ana" (case-insensitive)
- `GET /api/clientes/email/{email}` — busca cliente pelo e-mail exato

### Exercício 4.3 — Endpoint de Reativação
Adicione `PATCH /api/clientes/{id}/ativar` que reativa um cliente inativado.

### Exercício 4.4 — Desafio: Categoria de Produto
Adicione uma entidade `Categoria` (id, nome, descricao) com CRUD completo e associe ao `Produto` com um campo `categoriaId`.

---

## 🔗 Navegação

⬅️ [Módulo 03 — Primeiro Projeto](../03-primeiro-projeto/README.md) | ➡️ [Módulo 05 — Validação e Exceções](../05-validacao-excecoes/README.md)
