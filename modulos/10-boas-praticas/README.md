# Módulo 10 — Boas Práticas REST

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Aplicar convenções de nomenclatura e status codes corretos
- Versionar APIs sem quebrar clientes existentes
- Adicionar links HATEOAS às respostas
- Configurar CORS para acesso de outros domínios
- Implementar compressão de respostas
- Usar profiles para ambientes distintos

---

## 10.1 Checklist de Boas Práticas REST

### URLs

```
✅ Substantivos plurais:  /clientes, /produtos, /pedidos
✅ Minúsculas:            /clientes/42
✅ Hífens para espaços:   /tipos-produto (não /tipos_produto)
✅ Hierarquia clara:      /clientes/42/pedidos/7
✅ Query params p/ filtro: /clientes?nome=ana&ativo=true

❌ Verbos na URL:         /buscarCliente, /criarPedido
❌ Extensão de arquivo:   /clientes.json
❌ IDs na query string:   /clientes?id=42 (use /clientes/42)
```

### Status Codes

```
Criação bem-sucedida:    201 Created  (não 200!)
Delete bem-sucedido:     204 No Content  (não 200!)
Atualização parcial:     200 OK (PATCH com resposta)
Erro de validação:       422 Unprocessable Entity  (não 400!)
Email duplicado:         409 Conflict  (não 400!)
Token inválido:          401  (não 403!)
Sem permissão:           403  (não 401!)
```

### Headers importantes

```
POST /api/clientes
→ 201 Created
→ Location: http://localhost:8080/api/clientes/42  ← URI do recurso criado!
→ Content-Type: application/json

GET /api/clientes (lista paginada)
→ X-Total-Count: 150  ← total de registros (opcional)
→ Link: </api/clientes?pagina=1>; rel="next"  ← paginação por Link header
```

---

## 10.2 Versionamento de APIs

Quando a API precisa mudar de forma incompatível, use versionamento:

### Opção 1 — Versão na URL (mais comum)

```
/api/v1/clientes   ← versão atual, mantida para compatibilidade
/api/v2/clientes   ← nova versão com mudanças breaking
```

```java
@RestController
@RequestMapping("/api/v1/clientes")
@Tag(name = "Clientes v1")
public class ClienteV1Controller { ... }

@RestController
@RequestMapping("/api/v2/clientes")
@Tag(name = "Clientes v2")
public class ClienteV2Controller { ... }
```

### Opção 2 — Versão no Header

```
GET /api/clientes
Accept: application/vnd.seunome.v2+json
```

```java
@GetMapping(produces = "application/vnd.seunome.v1+json")
public ResponseEntity<ClienteV1Response> listarV1() { ... }

@GetMapping(produces = "application/vnd.seunome.v2+json")
public ResponseEntity<ClienteV2Response> listarV2() { ... }
```

### Quando versionar?

| Mudança | Precisa nova versão? |
|---------|---------------------|
| Adicionar campo opcional na resposta | ❌ Não |
| Adicionar novo endpoint | ❌ Não |
| Remover campo da resposta | ✅ Sim |
| Mudar tipo de um campo | ✅ Sim |
| Mudar semântica de um endpoint | ✅ Sim |
| Tornar campo obrigatório | ✅ Sim |

---

## 10.3 HATEOAS — Hypermedia as the Engine of Application State

HATEOAS permite que as respostas incluam links para ações relacionadas:

```json
{
  "id": 42,
  "nome": "Ana Silva",
  "email": "ana@email.com",
  "_links": {
    "self": {
      "href": "http://localhost:8080/api/clientes/42"
    },
    "pedidos": {
      "href": "http://localhost:8080/api/clientes/42/pedidos"
    },
    "inativar": {
      "href": "http://localhost:8080/api/clientes/42/inativar",
      "title": "Inativar cliente"
    }
  }
}
```

### Implementando HATEOAS

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-hateoas</artifactId>
</dependency>
```

```java
import org.springframework.hateoas.*;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.*;

@RestController
@RequestMapping("/api/v1/clientes")
public class ClienteHateoasController {

    @GetMapping("/{id}")
    public ResponseEntity<EntityModel<ClienteResponse>> buscarPorId(@PathVariable Long id) {
        ClienteResponse cliente = service.buscarPorId(id);

        EntityModel<ClienteResponse> model = EntityModel.of(cliente,
            linkTo(methodOn(ClienteHateoasController.class).buscarPorId(id))
                .withSelfRel(),
            linkTo(methodOn(ClienteHateoasController.class).listarTodos())
                .withRel("clientes"),
            linkTo(methodOn(PedidoController.class).listarPorCliente(id))
                .withRel("pedidos")
        );

        return ResponseEntity.ok(model);
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<ClienteResponse>>> listarTodos() {
        List<EntityModel<ClienteResponse>> clientes = service.listarTodos()
            .stream()
            .map(c -> EntityModel.of(c,
                linkTo(methodOn(ClienteHateoasController.class)
                    .buscarPorId(c.getId())).withSelfRel()))
            .toList();

        CollectionModel<EntityModel<ClienteResponse>> collection =
            CollectionModel.of(clientes,
                linkTo(methodOn(ClienteHateoasController.class).listarTodos())
                    .withSelfRel());

        return ResponseEntity.ok(collection);
    }
}
```

---

## 10.4 CORS — Cross-Origin Resource Sharing

Quando o frontend (React, Angular) está em domínio diferente da API:

```java
// Configuração global de CORS
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
            .allowedOrigins(
                "http://localhost:3000",   // React dev
                "http://localhost:4200",   // Angular dev
                "https://meusite.com"      // produção
            )
            .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
            .allowedHeaders("*")
            .allowCredentials(true)
            .maxAge(3600);  // cache do preflight por 1 hora
    }
}

// Ou por controller/método:
@CrossOrigin(origins = "http://localhost:3000")
@RestController
public class ClienteController { ... }
```

---

## 10.5 application.properties por Profile

```
src/main/resources/
├── application.properties           ← configurações comuns a todos
├── application-local.properties     ← ambiente local
├── application-staging.properties   ← homologação
└── application-prod.properties      ← produção
```

```properties
# application.properties (base)
spring.application.name=clientes-api
server.port=8080
spring.jackson.serialization.write-dates-as-timestamps=false

# application-local.properties
spring.datasource.url=jdbc:mysql://localhost:3306/clientesdb_dev
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
springdoc.swagger-ui.enabled=true
logging.level.com.seunome=DEBUG

# application-prod.properties
spring.datasource.url=${DB_URL}           # variável de ambiente
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASS}
spring.jpa.hibernate.ddl-auto=validate    # nunca altere schema em prod!
spring.jpa.show-sql=false
springdoc.swagger-ui.enabled=false        # ocultar Swagger em prod
logging.level.com.seunome=WARN
```

Ativando um profile:
```cmd
# Via variável de ambiente
SET SPRING_PROFILES_ACTIVE=local

# Via linha de comando
java -jar app.jar --spring.profiles.active=prod

# No application.properties (dev padrão)
spring.profiles.active=local
```

---

## 10.6 Compressão e Performance

```properties
# Compressão gzip das respostas (reduz tamanho ~70%)
server.compression.enabled=true
server.compression.mime-types=application/json,application/xml,text/plain
server.compression.min-response-size=1024

# Connection pool do banco (Hikari — padrão do Spring Boot)
spring.datasource.hikari.maximum-pool-size=10
spring.datasource.hikari.minimum-idle=5
spring.datasource.hikari.connection-timeout=30000
spring.datasource.hikari.idle-timeout=600000
```

---

## 📝 Exercícios

### Exercício 10.1 — Auditoria de Status Codes
Revise todos os seus controllers e certifique-se de que:
- `POST` retorna `201 Created` + `Location` header
- `DELETE` retorna `204 No Content`
- Erros de validação retornam `422`
- E-mail duplicado retorna `409`
- Recurso não encontrado retorna `404`

### Exercício 10.2 — Versionamento da API
Crie `ClienteV2Controller` com uma resposta `ClienteV2Response` que:
- Remove o campo `cpf` (dado sensível)
- Adiciona `nomeCompleto` (calculado: "primeiro + último nome")
- Adiciona `idadeAnos` (calculado a partir de dataNascimento)

### Exercício 10.3 — CORS para Frontend
Configure CORS para aceitar requisições de `http://localhost:3000` (React) em todos os endpoints. Teste com uma página HTML simples usando `fetch`.

### Exercício 10.4 — Desafio: Endpoint de Metadados
Crie `GET /api` (raiz) que retorna os links HATEOAS principais da API:
- `_links.clientes.href`
- `_links.produtos.href`
- `_links.pedidos.href`
- `_links.documentacao.href` (Swagger)

---

## 🏆 Próximo Passo

Você concluiu todos os módulos! Construa o Projeto Final.

➡️ [Projeto Final — API clientes-api completa](../../projetos/README.md)

---

## 🔗 Navegação

⬅️ [Módulo 09 — Segurança Básica](../09-seguranca-basica/README.md) | ➡️ [Projeto Final](../../projetos/README.md)
