# Módulo 09 — Segurança Básica com Spring Security

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Adicionar Spring Security ao projeto
- Configurar autenticação HTTP Basic
- Criar usuários em memória para desenvolvimento
- Proteger endpoints específicos com roles
- Liberar endpoints públicos (Swagger, health)
- Entender a base para implementar JWT no futuro

---

## 9.1 Adicionando Spring Security

### Dependência

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
```

Assim que esta dependência é adicionada:
- **Todos** os endpoints ficam protegidos imediatamente
- Uma senha aleatória é gerada e impressa no console:
  ```
  Using generated security password: 3b2a1c8d-...
  ```
- Login padrão: usuário `user`, senha gerada

---

## 9.2 Configuração de Segurança

```java
// config/SecurityConfig.java
package com.seunome.clientesapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Desabilitar CSRF para APIs REST stateless
            .csrf(csrf -> csrf.disable())

            // API REST não usa sessão
            .sessionManagement(sm ->
                sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // Regras de autorização
            .authorizeHttpRequests(auth -> auth
                // Endpoints públicos — sem autenticação
                .requestMatchers(
                    "/swagger-ui/**",
                    "/swagger-ui.html",
                    "/v3/api-docs/**",
                    "/api/saude",
                    "/api/saude/**"
                ).permitAll()

                // Qualquer pessoa autenticada pode fazer GET
                .requestMatchers(HttpMethod.GET, "/api/**").authenticated()

                // Somente ADMIN pode criar, atualizar, deletar
                .requestMatchers(HttpMethod.POST, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/**").hasRole("ADMIN")

                // Qualquer outra requisição exige autenticação
                .anyRequest().authenticated()
            )

            // Autenticação HTTP Basic
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        // APENAS PARA DESENVOLVIMENTO — use banco de dados em produção!
        var userComum = User.builder()
            .username("usuario")
            .password(passwordEncoder().encode("senha123"))
            .roles("USER")
            .build();

        var admin = User.builder()
            .username("admin")
            .password(passwordEncoder().encode("admin123"))
            .roles("ADMIN", "USER")
            .build();

        return new InMemoryUserDetailsManager(userComum, admin);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```

---

## 9.3 Testando com Postman

### Autenticação Basic Auth no Postman

1. Na requisição, vá em **Authorization**
2. Type: **Basic Auth**
3. Username: `admin`
4. Password: `admin123`

### Testando os cenários

```
# Como usuário comum — GET funciona
GET http://localhost:8080/api/clientes
Authorization: Basic dXN1YXJpbzpzZW5oYTEyMw==   (usuario:senha123 em base64)
→ 200 OK

# Como usuário comum — POST é bloqueado
POST http://localhost:8080/api/clientes
Authorization: Basic dXN1YXJpbzpzZW5oYTEyMw==
→ 403 Forbidden

# Sem autenticação
GET http://localhost:8080/api/clientes
→ 401 Unauthorized

# Sem autenticação — endpoint público
GET http://localhost:8080/api/saude
→ 200 OK (não precisa de autenticação)

# Swagger — público
GET http://localhost:8080/swagger-ui.html
→ 200 OK
```

---

## 9.4 Integrando Segurança com o Swagger

```java
// Na configuração OpenAPI — adicionar botão de autenticação:
@Bean
public OpenAPI customOpenAPI() {
    return new OpenAPI()
        .info(new Info().title("Clientes API").version("1.0.0"))
        .addSecurityItem(new SecurityRequirement().addList("basicAuth"))
        .components(new Components()
            .addSecuritySchemes("basicAuth",
                new SecurityScheme()
                    .name("basicAuth")
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("basic")
                    .description("Use admin/admin123 para acesso completo")));
}
```

No Swagger UI:
1. Clique no botão **Authorize 🔒**
2. Informe usuário e senha
3. Clique **Authorize**
4. Agora os endpoints protegidos funcionam no "Try it out"

---

## 9.5 Tratando o 401 e 403 no ExceptionHandler

```java
// No SecurityConfig — customizar resposta de erro de autenticação:
.exceptionHandling(ex -> ex
    .authenticationEntryPoint((request, response, authException) -> {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
            {
              "status": 401,
              "titulo": "Não autenticado",
              "detalhe": "Credenciais inválidas ou ausentes",
              "instancia": "%s"
            }
            """.formatted(request.getRequestURI()));
    })
    .accessDeniedHandler((request, response, accessDeniedException) -> {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("""
            {
              "status": 403,
              "titulo": "Acesso negado",
              "detalhe": "Você não tem permissão para acessar este recurso",
              "instancia": "%s"
            }
            """.formatted(request.getRequestURI()));
    })
)
```

---

## 9.6 Visão Geral: Do Basic Auth para JWT

O que aprendemos aqui é a base. Em aplicações reais usa-se **JWT (JSON Web Tokens)**:

```
Basic Auth (este módulo):
  Client → "Authorization: Basic base64(usuario:senha)" → Server
  Server verifica a cada requisição
  ↓ simples, mas senha trafega a cada chamada

JWT (próximo nível):
  Client → POST /login {usuario, senha} → Server
  Server → retorna token JWT assinado
  Client → "Authorization: Bearer {token}" → Server
  Server verifica assinatura do token (sem bater no banco!)
  ↓ escalável, stateless, padrão do mercado
```

Para implementar JWT em Spring Boot, explore:
- `spring-boot-starter-oauth2-resource-server`
- Biblioteca `jjwt` (io.jsonwebtoken)
- Spring Authorization Server

---

## 📝 Exercícios

### Exercício 9.1 — Roles Personalizadas
Configure as seguintes regras:
- `ROLE_VIEWER`: pode fazer GET em qualquer endpoint
- `ROLE_EDITOR`: pode fazer GET, POST, PUT, PATCH
- `ROLE_ADMIN`: acesso total incluindo DELETE
- Crie usuários para cada role e teste com Postman

### Exercício 9.2 — Endpoint /me
Crie `GET /api/usuario/me` que retorna os dados do usuário atualmente autenticado (nome, roles). Use `SecurityContextHolder.getContext().getAuthentication()`.

### Exercício 9.3 — Log de Acesso
Crie um filtro `AuditFilter extends OncePerRequestFilter` que registra no console:
- Método HTTP
- Path
- Usuário autenticado (ou "anônimo")
- Status da resposta
- Tempo de processamento

### Exercício 9.4 — Desafio: Proteger por Dono
Implemente uma regra: um usuário comum só pode ver/editar seus próprios dados (pelo ID).
Dica: use `@PreAuthorize("hasRole('ADMIN') or #id == authentication.principal.id")`.

---

## 🔗 Navegação

⬅️ [Módulo 08 — Swagger](../08-swagger-documentacao/README.md) | ➡️ [Módulo 10 — Boas Práticas REST](../10-boas-praticas/README.md)
