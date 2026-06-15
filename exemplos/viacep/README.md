# ViaCEP — Exemplo Completo de Consumo de API REST

> Este exemplo mostra como consumir a API pública ViaCEP usando Java puro (sem Spring),
> para entender o que acontece "por baixo dos panos" antes de usar o RestTemplate/WebClient.

---

## O que é o ViaCEP?

O [ViaCEP](https://viacep.com.br) é uma API REST pública e gratuita que retorna dados de
endereço a partir de um CEP brasileiro. É um exemplo perfeito para aprender a consumir APIs
porque é simples, não exige autenticação e retorna JSON.

**URL base:** `https://viacep.com.br/ws/`

---

## Testando no Navegador

Abra qualquer um desses links no seu browser:

```
https://viacep.com.br/ws/01310-100/json/
https://viacep.com.br/ws/01310100/json/
```

Você verá um JSON como este:
```json
{
  "cep": "01310-100",
  "logradouro": "Avenida Paulista",
  "complemento": "de 1 a 610 - lado par",
  "bairro": "Bela Vista",
  "localidade": "São Paulo",
  "uf": "SP",
  "ibge": "3550308",
  "gia": "1004",
  "ddd": "11",
  "siafi": "7107"
}
```

---

## Testando no Postman

1. Abra o Postman
2. Método: **GET**
3. URL: `https://viacep.com.br/ws/01310-100/json/`
4. Clique em **Send**
5. Observe: status `200 OK`, body JSON, headers de resposta

---

## Código Java — Consumindo ViaCEP sem Spring

```java
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Exemplo de consumo do ViaCEP usando apenas Java (java.net.http — Java 11+)
 * Execute com: javac ViaCepDemo.java && java ViaCepDemo
 */
public class ViaCepDemo {

    private static final String BASE_URL = "https://viacep.com.br/ws/%s/json/";

    public static void main(String[] args) throws Exception {
        // CEP para consultar
        String cep = "01310-100";

        // 1. Criar o cliente HTTP
        HttpClient client = HttpClient.newHttpClient();

        // 2. Montar a URL removendo hífen do CEP
        String cepLimpo = cep.replaceAll("[^0-9]", "");
        String url = String.format(BASE_URL, cepLimpo);

        System.out.println("Consultando: " + url);

        // 3. Criar a requisição GET
        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Accept", "application/json")
            .GET()
            .build();

        // 4. Enviar e obter a resposta como String
        HttpResponse<String> response = client.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        // 5. Analisar o resultado
        System.out.println("Status HTTP: " + response.statusCode());
        System.out.println("Resposta:");
        System.out.println(response.body());

        // 6. Verificar CEP inválido
        if (response.body().contains("\"erro\": true")) {
            System.out.println("⚠️ CEP não encontrado!");
        }
    }
}
```

**Saída esperada:**
```
Consultando: https://viacep.com.br/ws/01310100/json/
Status HTTP: 200
Resposta:
{
  "cep": "01310-100",
  "logradouro": "Avenida Paulista",
  ...
}
```

---

## Código Java — Parse Manual do JSON

Para trabalhar com os dados, precisamos "desempacotar" o JSON em um objeto Java.
No Spring, o Jackson faz isso automaticamente. Aqui, faremos manualmente:

```java
/**
 * Representação do endereço retornado pelo ViaCEP
 */
public class EnderecoViaCep {
    private String cep;
    private String logradouro;
    private String complemento;
    private String bairro;
    private String localidade;   // cidade
    private String uf;
    private String ibge;
    private String ddd;

    // Construtores, getters, setters e toString omitidos por brevidade
}
```

```java
// Com a biblioteca Jackson (que já vem no Spring Boot):
import com.fasterxml.jackson.databind.ObjectMapper;

ObjectMapper mapper = new ObjectMapper();
EnderecoViaCep endereco = mapper.readValue(response.body(), EnderecoViaCep.class);

System.out.println("Logradouro: " + endereco.getLogradouro());
System.out.println("Cidade: " + endereco.getLocalidade() + "/" + endereco.getUf());
```

---

## Como o Spring Facilita Isso

No Spring Boot, o mesmo código acima se reduz a:

```java
@Service
public class ViaCepService {

    private final RestTemplate restTemplate;

    public ViaCepService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public EnderecoViaCep buscarEndereco(String cep) {
        String cepLimpo = cep.replaceAll("[^0-9]", "");
        String url = "https://viacep.com.br/ws/" + cepLimpo + "/json/";

        // Uma linha! O Spring + Jackson fazem todo o trabalho
        return restTemplate.getForObject(url, EnderecoViaCep.class);
    }
}
```

O `RestTemplate` do Spring:
1. Monta a requisição HTTP
2. Envia para o servidor
3. Recebe a resposta
4. Converte automaticamente o JSON para o objeto Java
5. Retorna o objeto pronto para usar

**Você verá isso em ação no Módulo 06.**

---

## Tratando Erros do ViaCEP

O ViaCEP retorna `{"erro": true}` para CEPs inválidos (não um 404!).

```java
@Service
public class ViaCepService {

    public EnderecoViaCep buscarEndereco(String cep) {
        String cepLimpo = cep.replaceAll("[^0-9]", "");

        if (cepLimpo.length() != 8) {
            throw new IllegalArgumentException("CEP deve ter 8 dígitos: " + cep);
        }

        String url = "https://viacep.com.br/ws/" + cepLimpo + "/json/";

        try {
            EnderecoViaCep endereco = restTemplate.getForObject(url, EnderecoViaCep.class);

            if (endereco == null || Boolean.TRUE.equals(endereco.getErro())) {
                throw new RecursoNaoEncontradoException("CEP não encontrado: " + cep);
            }

            return endereco;

        } catch (RestClientException e) {
            throw new ServiceUnavailableException("Serviço ViaCEP indisponível. Tente novamente.");
        }
    }
}
```

---

## Exercício Prático

1. Consulte seu próprio CEP no navegador e no Postman
2. Consulte um CEP inválido (ex: `00000-000`) e observe a resposta
3. Consulte um CEP com hífen e sem hífen — a resposta é a mesma?
4. Identifique no JSON: qual campo corresponde à cidade? À rua? Ao estado?
5. Como você representaria esse JSON como uma classe Java?
