# 🏆 Projeto Final — clientes-api

## Sobre o Projeto

O **clientes-api** é o projeto integrador do curso. Construído em **4 etapas incrementais**, aplica todos os conceitos dos 10 módulos, resultando em uma API REST profissional, documentada e segura.

---

## 🗺️ Modelo de Domínio

```
┌─────────────┐    1     1 ┌─────────────┐
│   Cliente   │─────────── │   Endereco  │ ← populado via ViaCEP
└──────┬──────┘            └─────────────┘
       │ 1
       │
       │ N
┌──────┴──────┐    N     1 ┌─────────────┐
│   Pedido    │─────────── │   Cliente   │
└──────┬──────┘            └─────────────┘
       │ 1
       │
       │ N
┌──────┴──────┐    N     1 ┌─────────────┐
│ ItemPedido  │─────────── │   Produto   │
└─────────────┘            └──────┬──────┘
                                  │ N
                                  │
                                  │ M
                           ┌──────┴──────┐
                           │  Categoria  │
                           └─────────────┘
```

---

## 📁 Estrutura Final do Projeto

```
clientes-api/
└── src/main/java/com/seunome/clientesapi/
    ├── ClientesApiApplication.java
    ├── config/
    │   ├── OpenApiConfig.java
    │   ├── RestTemplateConfig.java
    │   ├── SecurityConfig.java
    │   └── CorsConfig.java
    ├── model/
    │   ├── Cliente.java
    │   ├── Endereco.java
    │   ├── Pedido.java
    │   ├── ItemPedido.java
    │   ├── Produto.java
    │   ├── Categoria.java
    │   └── StatusPedido.java (enum)
    ├── dto/
    │   ├── ClienteRequest.java
    │   ├── ClienteResponse.java
    │   ├── ProdutoRequest.java
    │   ├── ProdutoResponse.java
    │   ├── PedidoRequest.java
    │   ├── PedidoResponse.java
    │   ├── ItemPedidoRequest.java
    │   ├── ViaCepResponse.java
    │   ├── ErroResponse.java
    │   └── ErroValidacaoResponse.java
    ├── repository/
    │   ├── ClienteRepository.java
    │   ├── ProdutoRepository.java
    │   ├── PedidoRepository.java
    │   └── CategoriaRepository.java
    ├── service/
    │   ├── ClienteService.java
    │   ├── ProdutoService.java
    │   ├── PedidoService.java
    │   ├── ViaCepService.java
    │   └── CategoriaService.java
    ├── controller/
    │   ├── ClienteController.java
    │   ├── ProdutoController.java
    │   ├── PedidoController.java
    │   ├── EnderecoController.java
    │   └── SaudeController.java
    ├── exception/
    │   ├── ClienteNaoEncontradoException.java
    │   ├── ProdutoNaoEncontradoException.java
    │   ├── PedidoNaoEncontradoException.java
    │   ├── EmailJaCadastradoException.java
    │   ├── CepInvalidoException.java
    │   ├── CepNaoEncontradoException.java
    │   └── GlobalExceptionHandler.java
    └── specification/
        ├── ClienteSpecification.java
        └── ProdutoSpecification.java
```

---

## 🔨 Etapa 1 — Setup e Hello World (Módulos 01–03)

**Objetivo:** Projeto configurado, conectado ao MySQL, primeiro endpoint respondendo.

### Checklist Etapa 1

- [ ] Projeto criado via Spring Initializr com dependências corretas
- [ ] Banco `clientesdb` criado no MySQL
- [ ] `application.properties` configurado com conexão ao banco
- [ ] `SaudeController` respondendo em `GET /api/saude`
- [ ] Swagger UI acessível em `/swagger-ui.html`
- [ ] Aplicação sobe sem erros no console

### Código: SaudeController

```java
@RestController
@RequestMapping("/api")
@Tag(name = "Saúde", description = "Verificação do status da API")
public class SaudeController {

    @Operation(summary = "Verificar saúde da API")
    @ApiResponse(responseCode = "200", description = "API está operacional")
    @GetMapping("/saude")
    public ResponseEntity<Map<String, Object>> verificarSaude() {
        return ResponseEntity.ok(Map.of(
            "status", "UP",
            "aplicacao", "clientes-api",
            "versao", "1.0.0",
            "timestamp", LocalDateTime.now()
        ));
    }
}
```

---

## 🔨 Etapa 2 — CRUD de Clientes com Validação (Módulos 04–05)

**Objetivo:** CRUD completo de clientes com validação de dados e tratamento de erros padronizado.

### Endpoints Implementados

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/clientes` | Lista todos os clientes |
| GET | `/api/clientes/{id}` | Busca cliente por ID |
| POST | `/api/clientes` | Cadastra novo cliente |
| PUT | `/api/clientes/{id}` | Atualiza cliente |
| PATCH | `/api/clientes/{id}/inativar` | Inativa cliente |
| DELETE | `/api/clientes/{id}` | Remove cliente |

### Validações Implementadas

- `nome`: obrigatório, 2–100 chars
- `email`: obrigatório, formato válido, único
- `cpf`: formato e dígitos verificadores válidos
- `telefone`: padrão `(XX) XXXXX-XXXX`
- `dataNascimento`: deve ser data passada

### Erros Tratados

| Situação | Status | Resposta |
|----------|--------|---------|
| ID não encontrado | 404 | `ErroResponse` |
| E-mail duplicado | 409 | `ErroResponse` |
| Dados inválidos | 422 | `ErroValidacaoResponse` com lista de campos |
| JSON malformado | 400 | `ErroResponse` |
| Erro inesperado | 500 | `ErroResponse` genérica |

---

## 🔨 Etapa 3 — Relacionamentos e ViaCEP (Módulos 06–07)

**Objetivo:** Entidades relacionadas, integração com ViaCEP, paginação e filtros.

### Novos Endpoints

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/enderecos/cep/{cep}` | Busca endereço por CEP via ViaCEP |
| POST | `/api/clientes` | Agora aceita `cep` e preenche endereço |
| GET | `/api/clientes/{id}/pedidos` | Lista pedidos do cliente |
| POST | `/api/clientes/{id}/pedidos` | Cria pedido para o cliente |
| GET | `/api/pedidos/{id}` | Detalhe do pedido com itens |
| PATCH | `/api/pedidos/{id}/confirmar` | Confirma pedido |
| GET | `/api/produtos` | Lista produtos com paginação e filtros |
| POST | `/api/produtos` | Cadastra produto |

### Paginação implementada

```
GET /api/clientes?pagina=0&tamanho=10&ordenarPor=nome&nome=ana
GET /api/produtos?pagina=0&tamanho=20&categoriaId=3&precoMax=500
```

---

## 🔨 Etapa 4 — Documentação e Segurança (Módulos 08–10)

**Objetivo:** API totalmente documentada com Swagger e protegida com autenticação.

### Swagger UI Completo

- Todos os endpoints com `@Operation` e `@ApiResponse`
- Todos os DTOs com `@Schema`
- Botão de autenticação configurado
- Servidor de desenvolvimento e produção configurados
- Exemplos em cada endpoint

### Segurança Configurada

| Role | Permissões |
|------|-----------|
| Nenhuma | `/api/saude`, `/swagger-ui/**`, `/v3/api-docs/**` |
| `USER` | GET em todos os endpoints |
| `ADMIN` | Acesso total (GET, POST, PUT, PATCH, DELETE) |

### Usuários de Teste

```
usuario / senha123  → ROLE_USER
admin   / admin123  → ROLE_ADMIN
```

---

## 🧪 Coleção Postman Completa

Importe a especificação OpenAPI no Postman:
1. No Postman: **Import** → **Link**
2. URL: `http://localhost:8080/v3/api-docs`
3. Todos os endpoints são importados automaticamente!

### Cenários de Teste Sugeridos

```
1. Criar cliente com CEP válido → verificar endereço preenchido
2. Criar cliente com CEP inválido → verificar 400/404
3. Criar cliente com e-mail duplicado → verificar 409
4. Criar cliente com dados inválidos → verificar 422 + lista de erros
5. Buscar cliente inexistente → verificar 404
6. Fazer pedido para cliente com produtos → verificar cálculo
7. Listar com paginação → verificar metadados da página
8. Tentar POST sem autenticação → verificar 401
9. Tentar DELETE como ROLE_USER → verificar 403
```

---

## ✅ Checklist Final

### Funcionalidades
- [ ] CRUD completo de Clientes
- [ ] CRUD completo de Produtos e Categorias
- [ ] Pedidos com ItemPedido e cálculo de total
- [ ] Busca de endereço por CEP (ViaCEP)
- [ ] Paginação em todos os endpoints de listagem
- [ ] Filtros dinâmicos com Specification

### Qualidade
- [ ] Validação em todos os DTOs de entrada
- [ ] Tratamento de exceções com Problem Details (RFC 7807)
- [ ] Status codes corretos (201, 204, 404, 409, 422...)
- [ ] `Location` header no POST
- [ ] Nenhum `500` expõe stack trace

### Documentação
- [ ] Todos os endpoints com `@Operation` e `@ApiResponse`
- [ ] Todos os DTOs com `@Schema`
- [ ] Swagger UI funcional com autenticação
- [ ] Exportação da spec em `/v3/api-docs`

### Segurança
- [ ] Todos os endpoints protegidos por padrão
- [ ] Swagger e /saude são públicos
- [ ] Roles USER e ADMIN funcionando
- [ ] 401 e 403 retornam JSON estruturado

---

## 🚀 Próximos Passos

Com esta API construída, você está pronto para:

- **Testes automatizados**: JUnit 5 + Mockito + MockMvc
- **JWT**: substituir Basic Auth por tokens JWT
- **MySQL avançado**: índices, procedures, views
- **Deploy**: Docker + CI/CD
- **Spring Boot avançado**: caching, events, async
- **Microsserviços**: Spring Cloud, API Gateway
