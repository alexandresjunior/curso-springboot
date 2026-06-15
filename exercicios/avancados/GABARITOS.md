# Exercícios Intermediários e Avançados — Gabaritos (Módulos 06–10)

---

## Módulo 06 — Gabarito: Integração ViaCEP Completa

### Exercício 6.1 — ViaCepService com Tratamento de Erro

```java
// DTO de resposta do ViaCEP
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnderecoViaCep {
    private String cep;
    private String logradouro;
    private String complemento;
    private String bairro;
    private String localidade;
    private String uf;
    private String ddd;

    @JsonProperty("erro")
    private Boolean erro;

    public boolean isCepInvalido() {
        return Boolean.TRUE.equals(erro);
    }

    // getters e setters
}

// Service
@Service
public class ViaCepService {

    private final RestTemplate restTemplate;

    public ViaCepService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public EnderecoViaCep buscar(String cep) {
        String cepLimpo = cep.replaceAll("[^0-9]", "");

        if (cepLimpo.length() != 8) {
            throw new RegraDeNegocioException("CEP inválido: deve ter 8 dígitos. Recebido: " + cep);
        }

        String url = "https://viacep.com.br/ws/" + cepLimpo + "/json/";

        try {
            EnderecoViaCep endereco = restTemplate.getForObject(url, EnderecoViaCep.class);

            if (endereco == null || endereco.isCepInvalido()) {
                throw new RecursoNaoEncontradoException("CEP não encontrado: " + cep);
            }

            return endereco;

        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                "Serviço ViaCEP temporariamente indisponível. Tente novamente em instantes.");
        }
    }
}

// Configuração do RestTemplate como Bean
@Configuration
public class RestConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplateBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .readTimeout(Duration.ofSeconds(5))
            .build();
    }
}
```

---

## Módulo 07 — Gabarito: Paginação e Filtros Dinâmicos

### Exercício 7.1 — Listagem Paginada com Filtros

```java
// DTO de filtro
public record ClienteFiltro(
    String nome,
    String email,
    String cidade,
    Boolean ativo
) {}

// Specification
public class ClienteSpecs {

    public static Specification<Cliente> comNome(String nome) {
        return (root, query, cb) ->
            nome == null || nome.isBlank() ? null
            : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<Cliente> comEmail(String email) {
        return (root, query, cb) ->
            email == null ? null
            : cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%");
    }

    public static Specification<Cliente> ativo(Boolean ativo) {
        return (root, query, cb) ->
            ativo == null ? null : cb.equal(root.get("ativo"), ativo);
    }

    public static Specification<Cliente> montarFiltro(ClienteFiltro filtro) {
        return Specification
            .where(comNome(filtro.nome()))
            .and(comEmail(filtro.email()))
            .and(ativo(filtro.ativo()));
    }
}

// Repository
public interface ClienteRepository
        extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {}

// Service
public Page<ClienteResponse> listar(ClienteFiltro filtro, Pageable pageable) {
    Specification<Cliente> spec = ClienteSpecs.montarFiltro(filtro);
    return repository.findAll(spec, pageable).map(this::toResponse);
}

// Controller
@GetMapping
public ResponseEntity<Page<ClienteResponse>> listar(
        ClienteFiltro filtro,
        @PageableDefault(size = 10, sort = "nome") Pageable pageable) {
    return ResponseEntity.ok(service.listar(filtro, pageable));
}
```

---

## Módulo 08 — Gabarito: Swagger Completamente Anotado

### Exercício 8.1 — Controller Documentado

```java
@Tag(name = "Clientes", description = "Operações de gerenciamento de clientes")
@RestController
@RequestMapping("/v1/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService service;

    @Operation(
        summary = "Listar clientes",
        description = "Retorna lista paginada de clientes com filtros opcionais"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso"),
        @ApiResponse(responseCode = "401", description = "Não autenticado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class))),
    })
    @GetMapping
    public ResponseEntity<Page<ClienteResponse>> listar(
            @ParameterObject ClienteFiltro filtro,
            @ParameterObject @PageableDefault(size = 10) Pageable pageable) {
        return ResponseEntity.ok(service.listar(filtro, pageable));
    }

    @Operation(summary = "Buscar cliente por ID")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Cliente encontrado"),
        @ApiResponse(responseCode = "404", description = "Cliente não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    @GetMapping("/{id}")
    public ResponseEntity<ClienteResponse> buscar(
            @Parameter(description = "ID do cliente", example = "1")
            @PathVariable Long id) {
        return ResponseEntity.ok(service.buscar(id));
    }

    @Operation(summary = "Criar novo cliente")
    @ApiResponse(responseCode = "201", description = "Cliente criado com sucesso")
    @ApiResponse(responseCode = "422", description = "Dados inválidos")
    @PostMapping
    public ResponseEntity<ClienteResponse> criar(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                description = "Dados do novo cliente",
                required = true
            )
            @Valid @RequestBody ClienteRequest request,
            UriComponentsBuilder uriBuilder) {
        ClienteResponse response = service.criar(request);
        URI location = uriBuilder.path("/v1/clientes/{id}")
            .buildAndExpand(response.id()).toUri();
        return ResponseEntity.created(location).body(response);
    }
}

// DTO documentado
public record ClienteRequest(
    @Schema(description = "Nome completo", example = "Ana Lima Silva", minLength = 3, maxLength = 100)
    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 3, max = 100)
    String nome,

    @Schema(description = "Email válido e único", example = "ana@email.com")
    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email inválido")
    String email,

    @Schema(description = "CPF com ou sem formatação", example = "123.456.789-00")
    @NotBlank(message = "CPF é obrigatório")
    String cpf,

    @Schema(description = "Telefone com DDD", example = "(11) 98765-4321")
    String telefone
) {}
```

---

## Módulo 09 — Gabarito: Security + Swagger Integrado

### Exercício 9.1 — SecurityConfig Completa

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Swagger público
                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**",
                    "/actuator/saude"
                ).permitAll()
                // Leitura: USER ou ADMIN
                .requestMatchers(HttpMethod.GET, "/v1/**").hasAnyRole("USER", "ADMIN")
                // Escrita: apenas ADMIN
                .requestMatchers(HttpMethod.POST, "/v1/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/v1/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/v1/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/v1/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .httpBasic(basic -> basic
                .authenticationEntryPoint(customEntryPoint())
            );

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails user = User.builder()
            .username("usuario")
            .password(encoder.encode("senha123"))
            .roles("USER")
            .build();

        UserDetails admin = User.builder()
            .username("admin")
            .password(encoder.encode("admin@321"))
            .roles("ADMIN")
            .build();

        return new InMemoryUserDetailsManager(user, admin);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationEntryPoint customEntryPoint() {
        return (request, response, authException) -> {
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            String body = """
                {
                  "status": 401,
                  "erro": "Não autenticado",
                  "mensagem": "Credenciais ausentes ou inválidas."
                }
                """;
            response.getWriter().write(body);
        };
    }
}

// OpenAPI com autenticação configurada
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Clientes API")
                .version("1.0.0")
                .description("API REST de gestão de clientes, endereços e pedidos")
                .contact(new Contact()
                    .name("Seu Nome")
                    .email("contato@email.com"))
                .license(new License().name("MIT")))
            .addSecurityItem(new SecurityRequirement().addList("basicAuth"))
            .components(new Components()
                .addSecuritySchemes("basicAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("basic")
                        .description("Autenticação Basic Auth — use usuario:senha123 ou admin:admin@321")));
    }
}
```

---

## Módulo 10 — Gabarito: CORS e Profiles

### Exercício 10.1 — Configuração Multi-Ambiente

```java
// src/main/resources/application.properties (base)
spring.application.name=clientes-api
spring.profiles.active=local

// src/main/resources/application-local.properties
spring.datasource.url=jdbc:mysql://localhost:3306/clientes_db_dev
spring.datasource.username=app_user
spring.datasource.password=dev_pass
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
logging.level.br.com.seuapp=DEBUG

// src/main/resources/application-prod.properties
spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASS}
spring.jpa.show-sql=false
logging.level.root=WARN
server.compression.enabled=true
```

```java
// CorsConfig global
@Configuration
public class CorsConfig {

    @Value("${cors.allowed-origins:http://localhost:3000}")
    private String[] allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.asList(allowedOrigins));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
```
