# Módulo 03 — Primeiro Projeto Spring Boot

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Criar um projeto Spring Boot com Spring Initializr
- Entender a estrutura de pastas gerada
- Instalar e configurar o MySQL no Windows
- Conectar a aplicação ao MySQL via `application.properties`
- Criar e executar um endpoint Hello World
- Testar o endpoint com Postman

---

## 3.1 Spring Initializr — Criando o Projeto

**Spring Initializr** (https://start.spring.io) é o gerador oficial de projetos Spring Boot.

### Passo a passo

1. Acesse **https://start.spring.io**
2. Configure:

| Campo | Valor |
|-------|-------|
| Project | Maven |
| Language | Java |
| Spring Boot | 3.x.x (última estável) |
| Group | `com.seunome` |
| Artifact | `clientes-api` |
| Name | `clientes-api` |
| Packaging | Jar |
| Java | 21 |

3. Clique **Add Dependencies** e adicione:
   - ✅ `Spring Web` — endpoints REST
   - ✅ `Spring Data JPA` — persistência
   - ✅ `MySQL Driver` — driver JDBC
   - ✅ `Spring Boot DevTools` — reload automático em dev
   - ✅ `Validation` — Bean Validation

4. Clique **Generate** → baixa um ZIP

5. Extraia em `C:\Users\SeuNome\Documentos\projetos\clientes-api`

6. No VSCode: **File → Open Folder** → selecione a pasta extraída

---

## 3.2 Estrutura do Projeto

```
clientes-api/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/seunome/clientesapi/
│   │   │       └── ClientesApiApplication.java   ← ponto de entrada
│   │   └── resources/
│   │       ├── application.properties            ← configurações
│   │       ├── static/                           ← arquivos estáticos
│   │       └── templates/                        ← templates (não usamos em REST)
│   └── test/
│       └── java/
│           └── com/seunome/clientesapi/
│               └── ClientesApiApplicationTests.java
├── pom.xml                                       ← dependências Maven
└── mvnw / mvnw.cmd                               ← Maven Wrapper
```

### O pom.xml gerado

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
                             https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.x.x</version>     <!-- gerencia versões das dependências -->
    </parent>

    <groupId>com.seunome</groupId>
    <artifactId>clientes-api</artifactId>
    <version>0.0.1-SNAPSHOT</version>
    <name>clientes-api</name>

    <properties>
        <java.version>21</java.version>
    </properties>

    <dependencies>
        <!-- REST / MVC -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- JPA + Hibernate -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-jpa</artifactId>
        </dependency>

        <!-- Bean Validation -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Driver MySQL -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- DevTools: hot reload -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-devtools</artifactId>
            <scope>runtime</scope>
            <optional>true</optional>
        </dependency>

        <!-- Testes -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

---

## 3.3 Instalando o MySQL no Windows

### Download e Instalação

1. Acesse **https://dev.mysql.com/downloads/installer/**
2. Baixe o **MySQL Installer for Windows** (versão completa ~450 MB)
3. Execute o instalador
4. Escolha **Developer Default** (instala MySQL Server + Workbench)
5. Siga o assistente — na tela de senha defina uma senha segura para `root`
6. Conclua a instalação

### Verificando a Instalação

Abra o **Prompt de Comando** e execute:

```cmd
mysql -u root -p
```

Digite sua senha. Você verá:
```
mysql>
```

### Criando o Banco de Dados

```sql
-- No terminal mysql>
CREATE DATABASE clientesdb
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

-- Verificar
SHOW DATABASES;

-- Sair
EXIT;
```

---

## 3.4 Configurando a Conexão no Spring Boot

Edite `src/main/resources/application.properties`:

```properties
# ═══════════════════════════════════════
# Servidor
# ═══════════════════════════════════════
server.port=8080

# ═══════════════════════════════════════
# Banco de Dados — MySQL
# ═══════════════════════════════════════
spring.datasource.url=jdbc:mysql://localhost:3306/clientesdb?useSSL=false&serverTimezone=America/Sao_Paulo&allowPublicKeyRetrieval=true
spring.datasource.username=root
spring.datasource.password=SUA_SENHA_AQUI
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# ═══════════════════════════════════════
# JPA / Hibernate
# ═══════════════════════════════════════
# create-drop = recria tabelas ao iniciar (só em dev!)
# update      = atualiza schema sem apagar dados
# validate    = só valida, não altera
# none        = não faz nada (produção)
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

# ═══════════════════════════════════════
# Formato de datas no JSON
# ═══════════════════════════════════════
spring.jackson.serialization.write-dates-as-timestamps=false

# ═══════════════════════════════════════
# Logs
# ═══════════════════════════════════════
logging.level.com.seunome=DEBUG
logging.level.org.hibernate.SQL=DEBUG
```

> 🔒 **Segurança:** nunca commit credenciais reais no Git. Use variáveis de ambiente ou o Spring Cloud Config em produção.

---

## 3.5 Hello World — Primeira Aplicação Rodando

### Ponto de entrada da aplicação

```java
// src/main/java/com/seunome/clientesapi/ClientesApiApplication.java
package com.seunome.clientesapi;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ClientesApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(ClientesApiApplication.class, args);
    }
}
```

### Criando nosso primeiro Controller

Crie a pasta `controller` e o arquivo:

```java
// src/main/java/com/seunome/clientesapi/controller/SaudeController.java
package com.seunome.clientesapi.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SaudeController {

    @GetMapping("/saude")
    public Map<String, Object> verificarSaude() {
        return Map.of(
            "status", "UP",
            "aplicacao", "clientes-api",
            "versao", "1.0.0",
            "timestamp", LocalDateTime.now().toString()
        );
    }

    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of("mensagem", "Olá! A API está funcionando!");
    }
}
```

### Executando a Aplicação

**Via VSCode:**
1. Abra o arquivo `ClientesApiApplication.java`
2. Clique no botão ▶ **Run** acima do método `main`
3. Ou use o terminal: `./mvnw spring-boot:run`

**Saída esperada no console:**
```
  .   ____          _            __ _ _
 /\\ / ___'_ __ _ _(_)_ __  __ _ \ \ \ \
( ( )\___ | '_ | '_| | '_ \/ _` | \ \ \ \
 \\/  ___)| |_)| | | | | || (_| |  ) ) ) )
  '  |____| .__|_| |_|_| |_\__, | / / / /
 =========|_|==============|___/=/_/_/_/
 :: Spring Boot ::                (v3.x.x)

Started ClientesApiApplication in 2.345 seconds
```

### Testando no Postman

```
GET http://localhost:8080/api/saude
```

Resposta esperada:
```json
{
    "status": "UP",
    "aplicacao": "clientes-api",
    "versao": "1.0.0",
    "timestamp": "2024-01-15T10:30:45.123"
}
```

---

## 3.6 Extensões VSCode para Spring Boot

Instale também:
- **Spring Boot Extension Pack** (Pivotal/VMware) — inclui:
  - Spring Boot Tools
  - Spring Initializr
  - Spring Boot Dashboard

Com o **Spring Boot Dashboard** você pode:
- Ver todos os projetos Spring Boot
- Iniciar/parar com um clique
- Ver logs em tempo real

---

## 3.7 Estrutura de Pacotes Recomendada

Adotaremos a organização por **camadas**:

```
com.seunome.clientesapi/
├── ClientesApiApplication.java
│
├── controller/      ← recebe requisições HTTP, delega para service
│   └── ClienteController.java
│
├── service/         ← regras de negócio
│   └── ClienteService.java
│
├── repository/      ← acesso ao banco de dados
│   └── ClienteRepository.java
│
├── model/           ← entidades JPA (tabelas)
│   └── Cliente.java
│
├── dto/             ← Data Transfer Objects (entrada/saída da API)
│   ├── ClienteRequest.java
│   └── ClienteResponse.java
│
├── exception/       ← exceções customizadas e handlers
│   ├── ClienteNaoEncontradoException.java
│   └── GlobalExceptionHandler.java
│
└── config/          ← configurações (Swagger, Security, etc.)
    └── OpenApiConfig.java
```

---

## 📝 Exercícios

### Exercício 3.1 — Criar e rodar o projeto
1. Crie o projeto `clientes-api` via Spring Initializr com as dependências do módulo
2. Extraia e abra no VSCode
3. Configure o `application.properties` com o MySQL local
4. Execute a aplicação e confirme que subiu sem erros

### Exercício 3.2 — Endpoints de Status
Adicione ao `SaudeController`:
- `GET /api/versao` → retorna `{ "versao": "1.0.0", "java": "21", "spring": "3.x" }`
- `GET /api/hora` → retorna a hora atual no formato `{ "hora": "HH:mm:ss", "data": "dd/MM/yyyy" }`

### Exercício 3.3 — Parâmetros na URL
Crie um `SaudacaoController` com:
- `GET /api/ola/{nome}` → retorna `{ "mensagem": "Olá, {nome}! Bem-vindo à API." }`
- `GET /api/somar?a=5&b=3` → retorna `{ "resultado": 8 }`

### Exercício 3.4 — Explorando o DevTools
1. Adicione um endpoint qualquer ao controller
2. Com a aplicação rodando, faça uma alteração no código e salve
3. Observe o console: a aplicação reinicia automaticamente?

---

## 🔗 Navegação

⬅️ [Módulo 02 — Ecossistema Spring](../02-spring-introducao/README.md) | ➡️ [Módulo 04 — CRUD REST Completo](../04-rest-crud/README.md)
