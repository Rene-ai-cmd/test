package presentation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import metier.ServiceVente;
import metier.Vente;
import presentation.Requetes.ReferenceChaussette;
import presentation.Requetes.VenteRequete;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class VenteHttpHandler implements HttpHandler {

    private static final String BASE = "/ventes";
    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private final ServiceVente service;

    public VenteHttpHandler(ServiceVente service) {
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

        String[] morceaux = reste.substring(1).split("/");
        int id = parseId(morceaux[0]);

        if (morceaux.length != 1) {
            Reponses.erreur(exchange, 404, "Ressource introuvable");
            return;
        }

        if (methode.equals("PATCH")) {
            ajouterChaussettes(exchange, id);
        } else if (methode.equals("DELETE")) {
            annuler(exchange, id);
        } else {
            Reponses.erreur(exchange, 405, "Méthode non autorisée");
        }
    }

    private void lister(HttpExchange exchange) throws IOException, SQLException {
        Reponses.json(exchange, 200, service.listerVentes());
    }

    private void creer(HttpExchange exchange) throws IOException, SQLException {
        VenteRequete requete = lireCorps(exchange);
        Optional<Vente> creee = service.creerVente(requete.getClient(), lireIds(requete));
        if (creee.isEmpty()) {
            Reponses.erreur(exchange, 404, "Chaussette introuvable");
            return;
        }
        Reponses.json(exchange, 201, creee.get());
    }

    private void ajouterChaussettes(HttpExchange exchange, int venteId) throws IOException, SQLException {
        VenteRequete requete = lireCorps(exchange);
        Optional<Vente> miseAJour = service.ajouterChaussettes(venteId, lireIds(requete));
        if (miseAJour.isEmpty()) {
            Reponses.erreur(exchange, 404, "Vente ou chaussette introuvable");
            return;
        }
        Reponses.json(exchange, 200, miseAJour.get());
    }

    private void annuler(HttpExchange exchange, int venteId) throws IOException, SQLException {
        if (!service.annuler(venteId)) {
            Reponses.erreur(exchange, 404, "Vente introuvable (id " + venteId + ")");
            return;
        }
        Reponses.vide(exchange);
    }

    private VenteRequete lireCorps(HttpExchange exchange) throws IOException {
        return MAPPER.readValue(exchange.getRequestBody().readAllBytes(), VenteRequete.class);
    }

    private List<Integer> lireIds(VenteRequete requete) {
        if (requete.getChaussettes() == null) {
            throw new IllegalArgumentException("La liste de chaussettes est obligatoire");
        }
        List<Integer> ids = new ArrayList<>();
        for (ReferenceChaussette ref : requete.getChaussettes()) {
            if (ref == null || ref.getId() == null) {
                throw new IllegalArgumentException("L'id de chaque chaussette doit être un nombre entier");
            }
            ids.add(ref.getId());
        }
        return ids;
    }

    private int parseId(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Identifiant invalide : " + texte);
        }
    }
}