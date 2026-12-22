package presentation;

import com.sun.net.httpserver.HttpExchange;
import tools.jackson.core.JacksonException;

import java.io.IOException;


public class Erreurs {

    public static void repondre(HttpExchange exchange, Exception e) throws IOException {
        if (e instanceof IllegalArgumentException) {
            Reponses.erreur(exchange, 400, e.getMessage());
        } else if (e instanceof IllegalStateException) {
            Reponses.erreur(exchange, 409, e.getMessage());
        } else if (e instanceof JacksonException) {
            Reponses.erreur(exchange, 400, "Corps JSON invalide");
        } else {
            e.printStackTrace();
            Reponses.erreur(exchange, 500, "Erreur interne du serveur");
        }
    }
}