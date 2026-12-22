package presentation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import metier.Chaussette;
import metier.ErreurMetier;
import metier.ServiceInventaire;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


public class ChaussetteHttpHandler implements HttpHandler {

    private static final String BASE = "/chaussettes";
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final ServiceInventaire service;

    public ChaussetteHttpHandler(ServiceInventaire service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try {
            router(exchange);
        } catch (Exception e) {
            Erreurs.repondre(exchange, e);
        }
    }

    private void router(HttpExchange exchange) throws IOException, SQLException {
        String chemin = exchange.getRequestURI().getPath();
        String methode = exchange.getRequestMethod();

        if (!chemin.equals(BASE) && !chemin.startsWith(BASE + "/")) {
            Reponses.erreur(exchange, 404, "Ressource introuvable");
            return;
        }

        String reste = chemin.substring(BASE.length());

        if (reste.isEmpty() || reste.equals("/")) {
            if (methode.equals("GET")) {
                lister(exchange);
            } else if (methode.equals("POST")) {
                creer(exchange);
            } else {
                Reponses.erreur(exchange, 405, "Méthode non autorisée");
            }
            return;
        }

        String fin = reste.substring(1);
        if (fin.contains("/")) {
            Reponses.erreur(exchange, 404, "Ressource introuvable");
            return;
        }

        int id = parseId(fin);
        if (methode.equals("PUT")) {
            modifier(exchange, id);
        } else if (methode.equals("DELETE")) {
            supprimer(exchange, id);
        } else {
            Reponses.erreur(exchange, 405, "Méthode non autorisée");
        }
    }


    private void lister(HttpExchange exchange) throws IOException, SQLException {
        Map<String, String> parametres = lireParametres(exchange);
        List<Chaussette> resultat = service.rechercherDisponibles(
                parametres.get("couleur"), parametres.get("taille"));
        Reponses.json(exchange, 200, resultat);
    }

    private void creer(HttpExchange exchange) throws IOException, SQLException {
        Chaussette nouvelle = lireChaussette(exchange);
        Chaussette creee = service.ajouter(nouvelle);
        Reponses.json(exchange, 201, creee);
    }

    private void modifier(HttpExchange exchange, int id) throws IOException, SQLException {
        Chaussette nouvelles = lireChaussette(exchange);
        Chaussette modifiee = service.modifier(id, nouvelles);
        Reponses.json(exchange, 200, modifiee);
    }

    private void supprimer(HttpExchange exchange, int id) throws IOException, SQLException {
        service.supprimer(id);
        Reponses.vide(exchange);
    }

    private Map<String, String> lireParametres(HttpExchange exchange) {
        Map<String, String> parametres = new HashMap<>();
        String requete = exchange.getRequestURI().getRawQuery();
        if (requete == null) {
            return parametres;
        }
        for (String paire : requete.split("&")) {
            String[] morceaux = paire.split("=", 2);
            String cle = decoder(morceaux[0]);
            String valeur = morceaux.length == 2 ? decoder(morceaux[1]) : "";
            parametres.put(cle, valeur);
        }
        return parametres;
    }

    private String decoder(String texte) {
        return URLDecoder.decode(texte, StandardCharsets.UTF_8);
    }

    @SuppressWarnings("unchecked")
    private Chaussette lireChaussette(HttpExchange exchange) throws IOException {
        byte[] corps = exchange.getRequestBody().readAllBytes();
        Map<String, Object> donnees = MAPPER.readValue(corps, Map.class);
        return new Chaussette(0,
                texte(donnees, "taille"),
                texte(donnees, "couleur"),
                texte(donnees, "tissu"),
                prix(donnees));
    }

    private String texte(Map<String, Object> donnees, String cle) {
        Object valeur = donnees.get(cle);
        return valeur == null ? null : valeur.toString();
    }

    private double prix(Map<String, Object> donnees) {
        Object valeur = donnees.get("prix");
        if (!(valeur instanceof Number)) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Le prix est obligatoire et doit être un nombre");
        }
        return ((Number) valeur).doubleValue();
    }

    private int parseId(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Identifiant invalide : " + texte);
        }
    }
}