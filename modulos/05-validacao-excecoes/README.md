# Módulo 05 — Validação e Tratamento de Exceções

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Usar Bean Validation com anotações `@NotBlank`, `@Email`, `@Size` e outras
- Criar validações customizadas com `@Constraint`
- Centralizar o tratamento de exceções com `@RestControllerAdvice`
- Retornar erros no padrão RFC 7807 (Problem Details)
- Tratar erros de validação, negócio e erros genéricos de forma consistente

---

## 5.1 Bean Validation

O Spring Validation usa as anotações da especificação **Jakarta Bean Validation 3.0** (antes javax.validation).

### Anotações Principais

```java
// Strings
@NotNull              // campo não pode ser null
@NotBlank             // não pode ser null nem em branco (espaços não contam)
@NotEmpty             // não pode ser null nem vazio (espaços contam)
@Size(min=2, max=100) // comprimento da string
@Email                // formato de e-mail
@Pattern(regexp="...") // expressão regular

// Números
@Min(value=0)         // valor mínimo
@Max(value=100)       // valor máximo
@Positive             // > 0
@PositiveOrZero       // >= 0
@Negative             // < 0
@DecimalMin("0.01")   // valor mínimo decimal

// Datas
@Past                 // data no passado
@PastOrPresent        // passado ou hoje
@Future               // data no futuro
@FutureOrPresent      // futuro ou hoje

// Coleções
@NotEmpty             // coleção não pode ser vazia
@Size(min=1, max=5)   // tamanho da coleção
```

### Validators Extras do Hibernate

```xml
<!-- Inclui @CPF, @CNPJ, @Email (mais robusta), @URL, etc. -->
<!-- Já incluído no spring-boot-starter-validation -->
```

```java
import org.hibernate.validator.constraints.br.CPF;
import org.hibernate.validator.constraints.br.CNPJ;
import org.hibernate.validator.constraints.URL;

@CPF(message = "CPF inválido")
private String cpf;

@CNPJ(message = "CNPJ inválido")
private String cnpj;

@URL(message = "URL inválida")
private String website;
```

---

## 5.2 DTO com Validação Completa

```java
// dto/ClienteRequest.java
public class ClienteRequest {

    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 2, max = 100, message = "Nome deve ter entre {min} e {max} caracteres")
    private String nome;

    @NotBlank(message = "E-mail é obrigatório")
    @Email(message = "Formato de e-mail inválido")
    @Size(max = 150, message = "E-mail muito longo")
    private String email;

    @CPF(message = "CPF inválido")
    private String cpf;

    @Pattern(
        regexp = "^\\(\\d{2}\\) \\d{4,5}-\\d{4}$",
        message = "Telefone deve seguir o padrão (XX) XXXXX-XXXX"
    )
    private String telefone;

    @Past(message = "Data de nascimento deve ser uma data passada")
    private LocalDate dataNascimento;

    // getters/setters...
}
```

### Ativando a validação no Controller

```java
@PostMapping
public ResponseEntity<ClienteResponse> criar(
        @Valid @RequestBody ClienteRequest request) {  // ← @Valid ativa a validação!
    return ResponseEntity.created(location).body(service.criar(request));
}
```

Sem `@Valid`, as anotações de validação são ignoradas.

---

## 5.3 O Problema dos Erros Padrão do Spring

Sem customização, o Spring retorna:

```json
{
  "timestamp": "2024-01-15T10:30:00.000+00:00",
  "status": 400,
  "error": "Bad Request",
  "path": "/api/clientes"
}
```

Isso é inútil para o cliente da API — não diz o que está errado.

---

## 5.4 Problem Details — RFC 7807

O Spring Boot 3 implementa nativamente o padrão **RFC 7807 / RFC 9457** para erros:

```json
{
  "type": "https://api.seunome.com/erros/validacao",
  "title": "Erro de validação",
  "status": 422,
  "detail": "Um ou mais campos estão inválidos",
  "instance": "/api/clientes",
  "errors": [
    {
      "campo": "email",
      "mensagem": "Formato de e-mail inválido"
    },
    {
      "campo": "nome",
      "mensagem": "Nome deve ter entre 2 e 100 caracteres"
    }
  ]
}
```

---

## 5.5 Global Exception Handler

```java
// exception/GlobalExceptionHandler.java
package com.seunome.clientesapi.exception;

import com.seunome.clientesapi.dto.ErroResponse;
import com.seunome.clientesapi.dto.ErroValidacaoResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice  // aplica a TODOS os controllers
public class GlobalExceptionHandler {

    // ── Erros de validação (@Valid) ────────────────────────────────────────
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroValidacaoResponse> handleValidacao(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        List<ErroValidacaoResponse.CampoErro> campos = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(f -> new ErroValidacaoResponse.CampoErro(
                        f.getField(), f.getDefaultMessage()))
                .toList();

        var body = new ErroValidacaoResponse(
                422,
                "Erro de validação",
                "Um ou mais campos estão inválidos",
                request.getRequestURI(),
                LocalDateTime.now(),
                campos
        );

        return ResponseEntity.unprocessableEntity().body(body);
    }

    // ── Cliente não encontrado ─────────────────────────────────────────────
    @ExceptionHandler(ClienteNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> handleClienteNaoEncontrado(
            ClienteNaoEncontradoException ex,
            HttpServletRequest request) {

        var body = new ErroResponse(
                404, "Não encontrado", ex.getMessage(),
                request.getRequestURI(), LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    // ── E-mail já cadastrado ───────────────────────────────────────────────
    @ExceptionHandler(EmailJaCadastradoException.class)
    public ResponseEntity<ErroResponse> handleEmailDuplicado(
            EmailJaCadastradoException ex,
            HttpServletRequest request) {

        var body = new ErroResponse(
                409, "Conflito", ex.getMessage(),
                request.getRequestURI(), LocalDateTime.now()
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    // ── Erros genéricos (fallback) ─────────────────────────────────────────
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> handleGenerico(
            Exception ex,
            HttpServletRequest request) {

        // NUNCA exponha o stack trace em produção!
        var body = new ErroResponse(
                500, "Erro interno", "Ocorreu um erro inesperado. Tente novamente.",
                request.getRequestURI(), LocalDateTime.now()
        );

        return ResponseEntity.internalServerError().body(body);
    }
}
```

### DTOs de Erro

```java
// dto/ErroResponse.java
public record ErroResponse(
    int status,
    String titulo,
    String detalhe,
    String instancia,
    LocalDateTime timestamp
) {}

// dto/ErroValidacaoResponse.java
public class ErroValidacaoResponse {

    private int status;
    private String titulo;
    private String detalhe;
    private String instancia;
    private LocalDateTime timestamp;
    private List<CampoErro> erros;

    public record CampoErro(String campo, String mensagem) {}

    // construtor, getters...
}
```

---

## 5.6 Validação Customizada

Quando as anotações padrão não bastam, crie a sua:

### Exemplo: @SenhaForte

```java
// 1. Anotação
@Documented
@Constraint(validatedBy = SenhaForteValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface SenhaForte {
    String message() default "Senha fraca: mínimo 8 chars, 1 maiúscula, 1 número, 1 especial";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

// 2. Validador
public class SenhaForteValidator implements ConstraintValidator<SenhaForte, String> {

    @Override
    public boolean isValid(String senha, ConstraintValidatorContext ctx) {
        if (senha == null) return false;
        return senha.length() >= 8
            && senha.matches(".*[A-Z].*")        // pelo menos 1 maiúscula
            && senha.matches(".*[0-9].*")         // pelo menos 1 número
            && senha.matches(".*[!@#$%^&*].*");   // pelo menos 1 especial
    }
}

// 3. Uso
public class UsuarioRequest {
    @SenhaForte
    private String senha;
}
```

---

## 5.7 Validando Grupos (Groups)

Para validações diferentes em criar × atualizar:

```java
public interface CriarCliente {}
public interface AtualizarCliente {}

public class ClienteRequest {
    @NotBlank(groups = CriarCliente.class)
    @Size(min = 2, max = 100, groups = {CriarCliente.class, AtualizarCliente.class})
    private String nome;

    @NotBlank(groups = CriarCliente.class)  // obrigatório só na criação
    @Email(groups = {CriarCliente.class, AtualizarCliente.class})
    private String email;
}

// No Controller:
@PostMapping
public ResponseEntity<?> criar(
        @Validated(CriarCliente.class) @RequestBody ClienteRequest request) { ... }

@PutMapping("/{id}")
public ResponseEntity<?> atualizar(@PathVariable Long id,
        @Validated(AtualizarCliente.class) @RequestBody ClienteRequest request) { ... }
```

---

## 📝 Exercícios

### Exercício 5.1 — Validação Completa de Produto
Adicione validações ao `ProdutoRequest`:
- `nome`: obrigatório, 3–100 chars
- `preco`: obrigatório, maior que zero
- `estoque`: não negativo
- `descricao`: máximo 500 chars
- `codigoBarras`: padrão de 13 dígitos (EAN-13)

### Exercício 5.2 — Handler para HTTP 405 e 400
No `GlobalExceptionHandler`, adicione handlers para:
- `HttpRequestMethodNotSupportedException` → 405 com mensagem clara
- `HttpMessageNotReadableException` → 400 com "JSON malformado"
- `MissingServletRequestParameterException` → 400 indicando o parâmetro faltante

### Exercício 5.3 — Validação Customizada: @CepValido
Crie uma anotação `@CepValido` que verifica:
- 8 dígitos numéricos (com ou sem traço)
- Consulta o ViaCEP e rejeita CEPs que retornem `"erro": true`

### Exercício 5.4 — Desafio: Validação Cross-Field
Crie uma anotação de classe `@DatasFimApoesInicio` que valida:
- Dado um DTO com `dataInicio` e `dataFim`, `dataFim` deve ser após `dataInicio`

Aplique em um DTO `PeriodoRequest`.

---

## 🔗 Navegação

⬅️ [Módulo 04 — CRUD REST](../04-rest-crud/README.md) | ➡️ [Módulo 06 — Relacionamentos JPA](../06-relacionamentos/README.md)
