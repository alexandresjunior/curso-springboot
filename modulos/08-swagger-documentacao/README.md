# Módulo 08 — Documentação com Swagger / OpenAPI 3

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Configurar o `springdoc-openapi` no projeto
- Acessar e usar o Swagger UI interativo
- Documentar endpoints com `@Operation`, `@ApiResponse` e `@Parameter`
- Documentar DTOs com `@Schema`
- Organizar endpoints em grupos com `@Tag`
- Configurar informações gerais da API
- Proteger o Swagger em produção

---

## 8.1 Por que Documentar a API?

Uma API sem documentação é como uma biblioteca sem catálogo.
A documentação permite que:

- **Frontend** saiba exatamente quais endpoints existem e o que esperam
- **Outros serviços** integrem facilmente
- **Novos membros** da equipe entendam a API rapidamente
- **Testes automatizados** sejam gerados a partir do contrato
- **Clientes externos** consumam a API de forma autônoma

**OpenAPI 3** é o padrão aberto para descrever APIs REST.
**Swagger UI** é a interface visual gerada a partir da especificação OpenAPI.

---

## 8.2 Configurando springdoc-openapi

### Dependência no pom.xml

```xml
<!-- Swagger UI + OpenAPI 3 para Spring Boot 3 -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

### application.properties

```properties
# ═══════════════════════════════════════
# Swagger / OpenAPI
# ═══════════════════════════════════════
# URL da interface Swagger UI
springdoc.swagger-ui.path=/swagger-ui.html

# URL do JSON da especificação OpenAPI
springdoc.api-docs.path=/v3/api-docs

# Ordenar endpoints alfabeticamente
springdoc.swagger-ui.operations-sorter=alpha

# Mostrar exemplos de requisição/resposta
springdoc.swagger-ui.try-it-out-enabled=true

# Expandir todos os endpoints por padrão
springdoc.swagger-ui.doc-expansion=none
```

### Acessando o Swagger UI

Após iniciar a aplicação:
```
http://localhost:8080/swagger-ui.html
```

Você verá todos os endpoints documentados automaticamente!

---

## 8.3 Configuração Global da API

```java
// config/OpenApiConfig.java
package com.seunome.clientesapi.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.*;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.security.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Clientes API")
                .description("""
                    API REST para gestão de clientes, endereços e pedidos.
                    
                    ## Recursos disponíveis
                    - **Clientes**: CRUD completo com busca e filtros
                    - **Endereços**: Integração com ViaCEP para busca por CEP
                    - **Pedidos**: Gestão de pedidos com itens
                    - **Produtos**: Catálogo de produtos com categorias
                    
                    ## Autenticação
                    Use `Basic Auth` com as credenciais fornecidas.
                    """)
                .version("1.0.0")
                .contact(new Contact()
                    .name("Seu Nome")
                    .email("contato@seunome.com")
                    .url("https://github.com/seu-usuario"))
                .license(new License()
                    .name("MIT")
                    .url("https://opensource.org/licenses/MIT")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Desenvolvimento"),
                new Server().url("https://api.seunome.com").description("Produção")
            ))
            .addSecurityItem(new SecurityRequirement().addList("basicAuth"))
            .components(new io.swagger.v3.oas.models.Components()
                .addSecuritySchemes("basicAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("basic")));
    }
}
```

---

## 8.4 Documentando Controllers com @Tag e @Operation

```java
// controller/ClienteController.java
import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.tags.*;

@RestController
@RequestMapping("/api/clientes")
@Tag(name = "Clientes", description = "Operações de gerenciamento de clientes")
public class ClienteController {

    // ── GET /api/clientes ─────────────────────────────────────────────────
    @Operation(
        summary = "Listar clientes",
        description = "Retorna uma lista paginada de clientes com filtros opcionais"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "400", description = "Parâmetros de paginação inválidos",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    @GetMapping
    public ResponseEntity<Page<ClienteResponse>> listar(
            @Parameter(description = "Filtrar por nome (parcial, case-insensitive)")
            @RequestParam(required = false) String nome,

            @Parameter(description = "Filtrar por status ativo/inativo")
            @RequestParam(required = false) Boolean ativo,

            @Parameter(description = "Número da página (inicia em 0)", example = "0")
            @RequestParam(defaultValue = "0") int pagina,

            @Parameter(description = "Quantidade de itens por página (máx. 50)", example = "10")
            @RequestParam(defaultValue = "10") int tamanho) {

        return ResponseEntity.ok(service.listar(nome, ativo, pagina, tamanho));
    }

    // ── GET /api/clientes/{id} ────────────────────────────────────────────
    @Operation(summary = "Buscar cliente por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cliente encontrado",
            content = @Content(schema = @Schema(implementation = ClienteResponse.class))),
        @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> buscarPorId(
            @Parameter(description = "ID do cliente", example = "1", required = true)
            @PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    // ── POST /api/clientes ────────────────────────────────────────────────
    @Operation(
        summary = "Cadastrar novo cliente",
        description = "Cria um novo cliente. O e-mail deve ser único no sistema."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Cliente criado com sucesso",
            headers = @Header(name = "Location",
                description = "URL do cliente criado",
                schema = @Schema(type = "string"))),
        @ApiResponse(responseCode = "409", description = "E-mail já cadastrado"),
        @ApiResponse(responseCode = "422", description = "Dados de validação inválidos")
    })
    @PostMapping
    public ResponseEntity<ClienteResponse> criar(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Dados do novo cliente",
                required = true)
            @Valid @RequestBody ClienteRequest request) {

        ClienteResponse response = service.criar(request);
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest().path("/{id}")
            .buildAndExpand(response.getId()).toUri();
        return ResponseEntity.created(location).body(response);
    }

    // ── PUT /api/clientes/{id} ────────────────────────────────────────────
    @Operation(summary = "Atualizar cliente", description = "Substitui todos os dados do cliente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cliente atualizado"),
        @ApiResponse(responseCode = "404", description = "Cliente não encontrado"),
        @ApiResponse(responseCode = "409", description = "Novo e-mail já pertence a outro cliente"),
        @ApiResponse(responseCode = "422", description = "Dados inválidos")
    })
    @PutMapping("/{id}")
    public ResponseEntity<ClienteResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ClienteRequest request) {
        return ResponseEntity.ok(service.atualizar(id, request));
    }

    // ── DELETE /api/clientes/{id} ─────────────────────────────────────────
    @Operation(summary = "Remover cliente", description = "Remove permanentemente o cliente")
    @ApiResponse(responseCode = "204", description = "Cliente removido com sucesso")
    @ApiResponse(responseCode = "404", description = "Cliente não encontrado")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## 8.5 Documentando DTOs com @Schema

```java
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Dados para cadastro ou atualização de cliente")
public class ClienteRequest {

    @Schema(description = "Nome completo do cliente",
            example = "Ana Silva",
            requiredMode = Schema.RequiredMode.REQUIRED,
            minLength = 2, maxLength = 100)
    @NotBlank
    @Size(min = 2, max = 100)
    private String nome;

    @Schema(description = "E-mail único do cliente",
            example = "ana@email.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Email
    private String email;

    @Schema(description = "CPF no formato XXX.XXX.XXX-XX",
            example = "123.456.789-09")
    @CPF
    private String cpf;

    @Schema(description = "Telefone no formato (XX) XXXXX-XXXX",
            example = "(11) 99999-0001")
    private String telefone;

    @Schema(description = "Data de nascimento no formato ISO (YYYY-MM-DD)",
            example = "1995-03-15",
            type = "string", format = "date")
    @Past
    private LocalDate dataNascimento;
}

@Schema(description = "Dados do cliente retornados pela API")
public class ClienteResponse {

    @Schema(description = "ID único do cliente", example = "1")
    private Long id;

    @Schema(description = "Nome completo", example = "Ana Silva")
    private String nome;

    @Schema(description = "E-mail do cliente", example = "ana@email.com")
    private String email;

    @Schema(description = "CPF formatado", example = "123.456.789-09")
    private String cpf;

    @Schema(description = "Indica se o cliente está ativo", example = "true")
    private Boolean ativo;

    @Schema(description = "Data e hora do cadastro")
    private LocalDateTime criadoEm;
}
```

---

## 8.6 Documentando Erros

```java
@Schema(description = "Resposta de erro padrão")
public record ErroResponse(
    @Schema(description = "Código HTTP do erro", example = "404")
    int status,

    @Schema(description = "Título do erro", example = "Não encontrado")
    String titulo,

    @Schema(description = "Descrição detalhada do erro",
            example = "Cliente não encontrado com ID: 99")
    String detalhe,

    @Schema(description = "Path da requisição que gerou o erro",
            example = "/api/clientes/99")
    String instancia,

    @Schema(description = "Momento em que o erro ocorreu")
    LocalDateTime timestamp
) {}
```

---

## 8.7 Swagger UI — Guia de Uso

Após iniciar a aplicação e acessar `http://localhost:8080/swagger-ui.html`:

```
┌──────────────────────────────────────────────────────┐
│  Clientes API  v1.0.0                                │
│  API REST para gestão de clientes...                 │
├──────────────────────────────────────────────────────┤
│  ▼ Clientes                                          │
│    GET    /api/clientes      Listar clientes         │
│    POST   /api/clientes      Cadastrar novo cliente  │
│    GET    /api/clientes/{id} Buscar por ID           │
│    PUT    /api/clientes/{id} Atualizar               │
│    DELETE /api/clientes/{id} Remover                 │
│                                                      │
│  ▼ Endereços                                         │
│    GET    /api/enderecos/cep/{cep}  Buscar por CEP   │
├──────────────────────────────────────────────────────┤
│  [Authorize 🔒]                                      │
└──────────────────────────────────────────────────────┘
```

Para **testar um endpoint**:
1. Clique no endpoint (ex: `POST /api/clientes`)
2. Clique em **Try it out**
3. Edite o body com seus dados
4. Clique **Execute**
5. Veja o resultado (response code, body, headers)

---

## 8.8 Exportando a Especificação OpenAPI

A especificação OpenAPI em JSON fica disponível em:
```
http://localhost:8080/v3/api-docs
```

Em YAML:
```
http://localhost:8080/v3/api-docs.yaml
```

Você pode importar este JSON no Postman para gerar uma collection automaticamente!

---

## 📝 Exercícios

### Exercício 8.1 — Documentar o ProdutoController
Documente completamente o `ProdutoController` com:
- `@Tag` descritiva
- `@Operation` com summary e description para cada endpoint
- `@ApiResponse` para todos os status codes possíveis
- `@Parameter` para todos os path/query params

### Exercício 8.2 — Schemas Completos
Adicione `@Schema` em todos os campos dos DTOs `ProdutoRequest` e `ProdutoResponse` com: description, example, constraints (minLength, maxLength, minimum, maximum).

### Exercício 8.3 — Múltiplas Tags e Exemplos
Adicione a tag `"Utilitários"` ao `EnderecoController` e `SaudeController`. No endpoint de CEP, adicione exemplos de resposta com `@ExampleObject` para CEP válido e inválido.

### Exercício 8.4 — Desafio: Esconder Swagger em Produção
Configure a aplicação para:
- Em `dev` (profile `local`): Swagger acessível normalmente
- Em `prod` (profile `prod`): Swagger desabilitado via `springdoc.api-docs.enabled=false`

Use `application-local.properties` e `application-prod.properties`.

---

## 🔗 Navegação

⬅️ [Módulo 07 — Consultas Avançadas](../07-consultas-avancadas/README.md) | ➡️ [Módulo 09 — Segurança Básica](../09-seguranca-basica/README.md)
