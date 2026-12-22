package presentation;

import com.sun.net.httpserver.HttpExchange;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;


public class Reponses {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    public static void json(HttpExchange exchange, int codeHttp, Object corps) throws IOException {
        byte[] octets = MAPPER.writeValueAsBytes(corps);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(codeHttp, octets.length);
        try (OutputStream sortie = exchange.getResponseBody()) {
            sortie.write(octets);
        }
    }

    public static void erreur(HttpExchange exchange, int codeHttp, String message) throws IOException {
        Map<String, String> corps = new HashMap<>();
        corps.put("erreur", message);
        json(exchange, codeHttp, corps);
    }

    public static void vide(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(200, -1);
        exchange.close();
    }
}