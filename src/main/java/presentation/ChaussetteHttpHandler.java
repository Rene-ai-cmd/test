package presentation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import metier.Chaussette;
import metier.ServiceInventaire;
import presentation.Requetes.ChaussetteRequete;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;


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
        List<Chaussette> resultat = service.rechercherDisponibles(
                parametre(exchange, "couleur"), parametre(exchange, "taille"));
        Reponses.json(exchange, 200, resultat);
    }

    private void creer(HttpExchange exchange) throws IOException, SQLException {
        Chaussette creee = service.ajouter(versChaussette(lireCorps(exchange)));
        Reponses.json(exchange, 201, creee);
    }

    private void modifier(HttpExchange exchange, int id) throws IOException, SQLException {
        Chaussette nouvelles = versChaussette(lireCorps(exchange));
        Optional<Chaussette> modifiee = service.modifier(id, nouvelles);
        if (modifiee.isEmpty()) {
            Reponses.erreur(exchange, 404, "Chaussette introuvable (id " + id + ")");
            return;
        }
        Reponses.json(exchange, 200, modifiee.get());
    }

    private void supprimer(HttpExchange exchange, int id) throws IOException, SQLException {
        if (!service.supprimer(id)) {
            Reponses.erreur(exchange, 404, "Chaussette introuvable (id " + id + ")");
            return;
        }
        Reponses.vide(exchange);
    }

    private String parametre(HttpExchange exchange, String nom) {
        String requete = exchange.getRequestURI().getQuery();
        if (requete == null) {
            return null;
        }
        for (String paire : requete.split("&")) {
            if (paire.startsWith(nom + "=")) {
                return paire.substring(nom.length() + 1);
            }
        }
        return null;
    }

    private ChaussetteRequete lireCorps(HttpExchange exchange) throws IOException {
        return MAPPER.readValue(exchange.getRequestBody().readAllBytes(), ChaussetteRequete.class);
    }

    private Chaussette versChaussette(ChaussetteRequete requete) {
        double prix = requete.getPrix() == null ? 0 : requete.getPrix();
        return new Chaussette(0, requete.getTaille(), requete.getCouleur(), requete.getTissu(), prix);
    }

    private int parseId(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Identifiant invalide : " + texte);
        }
    }
}