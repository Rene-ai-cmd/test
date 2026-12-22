package presentation;

import com.sun.net.httpserver.HttpExchange;
import metier.ErreurMetier;
import tools.jackson.core.JacksonException;

import java.io.IOException;

public class Erreurs {

    public static void repondre(HttpExchange exchange, Exception e) throws IOException {
        if (e instanceof ErreurMetier) {
            ErreurMetier erreur = (ErreurMetier) e;
            Reponses.erreur(exchange, codeHttp(erreur.getMotif()), erreur.getMessage());
        } else if (e instanceof JacksonException) {
            Reponses.erreur(exchange, 400, "Corps JSON invalide");
        } else {
            // Le détail part dans la console, le client ne voit qu'un message générique
            e.printStackTrace();
            Reponses.erreur(exchange, 500, "Erreur interne du serveur");
        }
    }

    private static int codeHttp(ErreurMetier.Motif motif) {
        if (motif == ErreurMetier.Motif.INVALIDE) {
            return 400;
        }
        if (motif == ErreurMetier.Motif.INTROUVABLE) {
            return 404;
        }
        return 409;
    }
}