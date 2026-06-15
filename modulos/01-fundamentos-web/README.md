# Módulo 01 — Fundamentos da Web

## 🎯 Objetivos do Módulo

Ao final deste módulo você será capaz de:
- Explicar o modelo cliente-servidor e o papel do HTTP
- Descrever os métodos HTTP e seus significados semânticos
- Interpretar status codes de resposta
- Entender o que é uma API REST e seus princípios
- Ler e escrever JSON com fluência
- Consumir a API pública ViaCEP via navegador e Postman

---

## 1.1 Como a Web Funciona

Toda comunicação na web segue o modelo **cliente-servidor**:

```
 ┌──────────────┐     Requisição HTTP     ┌──────────────┐
 │   CLIENTE    │  ──────────────────►    │   SERVIDOR   │
 │  (browser,   │                         │    (API)     │
 │  Postman,    │  ◄──────────────────    │              │
 │  app mobile) │     Resposta HTTP       │              │
 └──────────────┘                         └──────────────┘
```

1. O **cliente** envia uma **requisição**: "me dê os dados do CEP 01310-100"
2. O **servidor** processa e retorna uma **resposta**: `{ "logradouro": "Av. Paulista" }`

### Anatomia de uma Requisição HTTP

```
GET /ws/01310100/json/ HTTP/1.1        ← método + path + versão
Host: viacep.com.br                    ← servidor de destino
Accept: application/json               ← formato esperado na resposta
                                       ← linha em branco obrigatória
                                       ← body (vazio para GET)
```

### Anatomia de uma Resposta HTTP

```
HTTP/1.1 200 OK                        ← versão + código de status
Content-Type: application/json         ← formato do body
                                       ← linha em branco
{                                      ← body com os dados
  "cep": "01310-100",
  "logradouro": "Avenida Paulista",
  "localidade": "São Paulo",
  "uf": "SP"
}
```

---

## 1.2 Métodos HTTP — O Vocabulário das APIs

| Método | Semântica | Analogia |
|--------|-----------|---------|
| `GET` | **Buscar** dados — somente leitura | "Me mostre o cardápio" |
| `POST` | **Criar** novo recurso | "Quero fazer um pedido" |
| `PUT` | **Substituir** recurso inteiro | "Refaça meu pedido com este" |
| `PATCH` | **Atualizar** parcialmente | "Só mude a quantidade" |
| `DELETE` | **Remover** recurso | "Cancela meu pedido" |

### Segurança e Idempotência

| Método | Seguro? | Idempotente? |
|--------|:-------:|:------------:|
| GET | ✅ Não altera dados | ✅ Mesma resposta sempre |
| POST | ❌ Cria dados | ❌ Cada chamada cria um novo |
| PUT | ❌ Altera dados | ✅ Repetir = mesmo resultado |
| PATCH | ❌ Altera dados | ⚠️ Depende |
| DELETE | ❌ Remove dados | ✅ Deletar já deletado = ok |

---

## 1.3 Status Codes HTTP

### 2xx — Sucesso ✅

| Código | Quando usar |
|--------|-------------|
| `200 OK` | GET, PUT, PATCH bem-sucedidos |
| `201 Created` | POST que criou recurso — inclua `Location` header |
| `204 No Content` | DELETE bem-sucedido — sem body |

### 4xx — Erro do Cliente ❌

| Código | Situação |
|--------|---------|
| `400 Bad Request` | JSON malformado, parâmetro faltando |
| `401 Unauthorized` | Token ausente ou inválido |
| `403 Forbidden` | Autenticado mas sem permissão |
| `404 Not Found` | Recurso inexistente |
| `409 Conflict` | E-mail duplicado, violação de unicidade |
| `422 Unprocessable Entity` | Dados com erro de validação |

### 5xx — Erro do Servidor 🔥

| Código | Situação |
|--------|---------|
| `500 Internal Server Error` | Bug inesperado (não deixe chegar ao cliente) |
| `503 Service Unavailable` | Sobrecarga ou manutenção |

---

## 1.4 O que é REST?

**REST (Representational State Transfer)** é um estilo arquitetural proposto por Roy Fielding em 2000 para orientar o design de sistemas distribuídos na web.

### Princípios Práticos

| Princípio | O que significa |
|-----------|----------------|
| **Stateless** | Cada requisição carrega tudo que o servidor precisa; sem sessão armazenada no servidor |
| **Uniform Interface** | URLs nomeiam recursos; métodos HTTP expressam ações; respostas são consistentes |
| **Client-Server** | Frontend e backend totalmente separados; evoluem independentemente |
| **Cacheable** | Respostas indicam se podem ser armazenadas em cache |

### Design de URLs RESTful

```
# Coleção de recursos — substantivo no plural, minúsculo
GET    /clientes              → lista todos
POST   /clientes              → cria novo

# Recurso individual — ID no path
GET    /clientes/42           → busca o cliente 42
PUT    /clientes/42           → substitui o cliente 42 inteiro
PATCH  /clientes/42           → atualiza campo(s) do cliente 42
DELETE /clientes/42           → remove o cliente 42

# Recurso aninhado
GET    /clientes/42/pedidos   → pedidos do cliente 42
POST   /clientes/42/pedidos   → cria pedido para o cliente 42

# Filtros via query parameters
GET    /clientes?nome=ana&ativo=true&pagina=1&tamanho=20
```

### Correto × Errado

| ✅ URL REST | ❌ Anti-padrão |
|-----------|--------------|
| `GET /clientes` | `GET /getClientes` |
| `POST /clientes` | `POST /criarCliente` |
| `DELETE /clientes/5` | `GET /deletarCliente?id=5` |
| `/clientes/42/pedidos` | `/buscarPedidosPorCliente?id=42` |

---

## 1.5 JSON — A Linguagem das APIs

JSON (JavaScript Object Notation) é o formato padrão de dados em APIs REST.

```json
{
  "id": 1,
  "nome": "Ana Silva",
  "email": "ana@email.com",
  "ativo": true,
  "saldo": 1500.50,
  "observacao": null,
  "endereco": {
    "cep": "01310-100",
    "logradouro": "Av. Paulista",
    "numero": "1578",
    "cidade": "São Paulo",
    "uf": "SP"
  },
  "telefones": [
    "(11) 99999-0001",
    "(11) 3333-0002"
  ],
  "pedidos": [
    { "id": 101, "total": 250.00, "status": "PAGO" },
    { "id": 102, "total": 89.90,  "status": "PENDENTE" }
  ]
}
```

### Tipos de Dados JSON

| Tipo | Exemplo | Detalhe |
|------|---------|---------|
| String | `"São Paulo"` | Sempre aspas duplas |
| Number | `42`, `3.14` | Ponto decimal, não vírgula |
| Boolean | `true`, `false` | Sem aspas, minúsculas |
| Null | `null` | Sem aspas, minúsculo |
| Object | `{ "k": "v" }` | Par chave-valor |
| Array | `[1, "a", true]` | Colchetes, misto permitido |

### Erros Comuns

```json
// ❌ Errado — vírgula no último elemento
{ "nome": "Ana", "idade": 28, }

// ❌ Errado — aspas simples
{ 'nome': 'Ana' }

// ❌ Errado — decimal com vírgula
{ "preco": 29,90 }

// ✅ Correto
{ "nome": "Ana", "idade": 28, "preco": 29.90 }
```

---

## 1.6 ViaCEP — Sua Primeira API REST na Prática

**ViaCEP** é uma API pública e gratuita para consulta de CEPs brasileiros. Usaremos ela para entender REST de forma concreta antes de construir a nossa própria.

**Base URL:** `https://viacep.com.br/ws/`

### Experimento 1 — Consulta por CEP

Cole no navegador:
```
https://viacep.com.br/ws/01310100/json/
```

Resposta:
```json
{
  "cep": "01310-100",
  "logradouro": "Avenida Paulista",
  "complemento": "de 1 a 610 - lado par",
  "bairro": "Bela Vista",
  "localidade": "São Paulo",
  "uf": "SP",
  "ibge": "3550308",
  "ddd": "11"
}
```

Análise:
- Método: `GET` (só leitura)
- Path param: `01310100` (o CEP limpo)
- Status: `200 OK`
- Body: JSON com campos do endereço

### Experimento 2 — CEP Inexistente

```
https://viacep.com.br/ws/99999999/json/
```

Resposta: `{ "erro": "true" }` com status `200 OK`

> 💡 **Observação de design:** o ViaCEP retorna `200` mesmo para CEP inválido.
> Na nossa API faremos diferente: retornaremos `404 Not Found` para recursos inexistentes,
> seguindo fielmente o padrão REST.

### Experimento 3 — Busca por Logradouro

```
https://viacep.com.br/ws/SP/SaoPaulo/AvenidaPaulista/json/
                          ↑uf    ↑cidade       ↑logradouro (mín. 3 chars)
```

Retorna uma lista de CEPs que correspondem à busca.

### Mapeando a API ViaCEP para REST

| Elemento da Requisição | Valor |
|------------------------|-------|
| Método HTTP | `GET` |
| Recurso | `/ws/{cep}/json/` |
| Parâmetro de path | `{cep}` = 8 dígitos |
| Formato aceito | `json`, `xml`, `piped` |
| Autenticação | Nenhuma (API pública) |
| Rate limit | Não declarado |

---

## 1.7 Postman — Sua Bancada de Testes

O Postman é o padrão da indústria para testar APIs REST manualmente.

### Instalação

1. Acesse **https://www.postman.com/downloads/**
2. Baixe o instalador para Windows
3. Instale e crie uma conta gratuita (ou pule este passo)

### Primeira Requisição

1. Clique **New** → **HTTP**
2. Método: `GET`
3. URL: `https://viacep.com.br/ws/01310100/json/`
4. **Send**
5. Observe: **Status** (`200 OK`), **Time**, **Body** (Pretty / Raw)

### Criando uma Collection

1. **Collections** → **+** → nome: `ViaCEP`
2. Dentro dela, crie pastas: `Consultas Válidas`, `Casos de Erro`
3. Salve suas 3 requisições dos experimentos acima

### Dica: Variáveis de Ambiente

```
Variável: BASE_URL = https://viacep.com.br/ws
Uso na URL: {{BASE_URL}}/01310100/json/
```

Isso permite trocar a base URL facilmente (dev/staging/prod).

---

## 1.8 Exemplo Java — Consumindo ViaCEP

Veja o arquivo completo em [`exemplos/viacep/ViaCepDemo.java`](../../exemplos/viacep/ViaCepDemo.java).

Prévia usando `HttpClient` nativa do Java 11+:

```java
import java.net.URI;
import java.net.http.*;

public class ViaCepDemo {

    private static final String BASE = "https://viacep.com.br/ws/";
    private final HttpClient client = HttpClient.newHttpClient();

    public String buscarCep(String cep) throws Exception {
        String cepLimpo = cep.replaceAll("[^0-9]", "");

        if (cepLimpo.length() != 8)
            throw new IllegalArgumentException("CEP deve ter 8 dígitos.");

        var request = HttpRequest.newBuilder()
            .uri(URI.create(BASE + cepLimpo + "/json/"))
            .header("Accept", "application/json")
            .GET()
            .build();

        var response = client.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("Status HTTP: " + response.statusCode());
        System.out.println("Body: " + response.body());
        return response.body();
    }

    public static void main(String[] args) throws Exception {
        var demo = new ViaCepDemo();

        System.out.println("=== CEP válido ===");
        demo.buscarCep("01310-100");

        System.out.println("\n=== Palácio do Planalto ===");
        demo.buscarCep("70150900");

        System.out.println("\n=== CEP inválido ===");
        demo.buscarCep("99999999");
    }
}
```

> No Spring Boot, usaremos `RestTemplate` e `WebClient` — muito mais convenientes e integrados ao framework.

---

## 📝 Exercícios

### Exercício 1.1 — Explorando ViaCEP no Postman
Consulte os CEPs abaixo e documente: status HTTP, campos retornados, diferença entre CEP válido e inválido:
- `20040-020` (Rio de Janeiro — Centro)
- `40010-000` (Salvador — Centro)
- `30130-110` (Belo Horizonte — Funcionários)
- `00000-000` (inválido)

Crie uma Collection no Postman com todas as requisições salvas.

### Exercício 1.2 — Métodos HTTP Corretos
Para cada operação, indique o método adequado e justifique:
- Listar todos os produtos de uma loja online
- Cadastrar um novo usuário
- Atualizar completamente as informações de um produto
- Alterar apenas o estoque de um produto (sem mexer no preço)
- Excluir uma avaliação
- Buscar um cliente pelo ID

### Exercício 1.3 — Status Codes
Associe o status HTTP mais adequado a cada cenário:
- Usuário enviou token de autenticação expirado
- Produto com ID 999 não existe no banco
- Criação de cliente bem-sucedida
- E-mail já pertence a outro cadastro
- NullPointerException inesperado no servidor
- Requisição com JSON malformado (chave sem aspas)

### Exercício 1.4 — Design de URLs RESTful
Projete URLs REST para um sistema de **agendamento médico** com:
- Recursos: Médicos, Pacientes, Consultas, Especialidades
- Relacionamentos: consulta tem médico e paciente; médico tem especialidade
- Filtros necessários: consultas por data, por médico, por status (agendada/realizada/cancelada)

### Exercício 1.5 — Modelando em JSON
Crie um JSON representando um pedido de e-commerce completo com:
- Dados do cliente (nome, email, documento)
- Lista de itens (produto, quantidade, preço unitário, subtotal)
- Endereço de entrega (buscar no ViaCEP um CEP real)
- Forma de pagamento
- Total, desconto aplicado, status do pedido

---

## 🔗 Navegação

➡️ [Módulo 02 — Ecossistema Spring](../02-spring-introducao/README.md)
