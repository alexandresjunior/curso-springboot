import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Módulo 01 — Exemplo de consumo do ViaCEP com Java puro (sem Spring)
 *
 * Compile e execute:
 *   javac ViaCepDemo.java
 *   java ViaCepDemo
 *
 * Requisitos: JDK 11 ou superior
 */
public class ViaCepDemo {

    private static final String BASE_URL = "https://viacep.com.br/ws/%s/json/";

    public static void main(String[] args) throws Exception {
        // Teste 1: CEP válido com hífen
        consultarCep("01310-100");

        System.out.println("\n" + "─".repeat(50) + "\n");

        // Teste 2: CEP válido sem hífen
        consultarCep("20040020");

        System.out.println("\n" + "─".repeat(50) + "\n");

        // Teste 3: CEP inexistente
        consultarCep("00000000");
    }

    public static void consultarCep(String cep) throws Exception {
        String cepLimpo = cep.replaceAll("[^0-9]", "");

        System.out.println("CEP consultado  : " + cep);
        System.out.println("CEP normalizado : " + cepLimpo);

        if (cepLimpo.length() != 8) {
            System.out.println("❌ CEP deve ter 8 dígitos!");
            return;
        }

        HttpClient client = HttpClient.newHttpClient();

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(String.format(BASE_URL, cepLimpo)))
            .header("Accept", "application/json")
            .GET()
            .build();

        HttpResponse<String> response = client.send(
            request,
            HttpResponse.BodyHandlers.ofString()
        );

        System.out.println("Status HTTP     : " + response.statusCode());

        String body = response.body();

        if (body.contains("\"erro\": true") || body.contains("\"erro\":true")) {
            System.out.println("❌ CEP não encontrado na base do ViaCEP.");
        } else {
            System.out.println("✅ Endereço encontrado:");
            // Extração manual simples (em produção usaríamos Jackson)
            System.out.println(extrairCampo(body, "logradouro") + ", "
                + extrairCampo(body, "bairro"));
            System.out.println(extrairCampo(body, "localidade") + " - "
                + extrairCampo(body, "uf"));
            System.out.println("CEP: " + extrairCampo(body, "cep"));
        }
    }

    /** Extrai o valor de um campo JSON de forma simplificada (sem biblioteca) */
    private static String extrairCampo(String json, String campo) {
        String chave = "\"" + campo + "\": \"";
        int inicio = json.indexOf(chave);
        if (inicio == -1) return "(não encontrado)";
        inicio += chave.length();
        int fim = json.indexOf("\"", inicio);
        return json.substring(inicio, fim);
    }
}
