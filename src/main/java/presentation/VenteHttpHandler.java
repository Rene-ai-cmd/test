package presentation;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import metier.ErreurMetier;
import metier.ServiceVente;
import metier.Vente;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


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
        Map<String, Object> donnees = lireCorps(exchange);
        String client = texte(donnees, "client");
        List<Integer> ids = lireIds(donnees);

        Vente creee = service.creerVente(client, ids);
        Reponses.json(exchange, 201, creee);
    }

    private void ajouterChaussettes(HttpExchange exchange, int venteId) throws IOException, SQLException {
        Map<String, Object> donnees = lireCorps(exchange);
        List<Integer> ids = lireIds(donnees);

        Vente miseAJour = service.ajouterChaussettes(venteId, ids);
        Reponses.json(exchange, 200, miseAJour);
    }

    private void annuler(HttpExchange exchange, int venteId) throws IOException, SQLException {
        service.annuler(venteId);
        Reponses.vide(exchange);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> lireCorps(HttpExchange exchange) throws IOException {
        byte[] corps = exchange.getRequestBody().readAllBytes();
        return MAPPER.readValue(corps, Map.class);
    }

    private String texte(Map<String, Object> donnees, String cle) {
        Object valeur = donnees.get(cle);
        return valeur == null ? null : valeur.toString();
    }

    private List<Integer> lireIds(Map<String, Object> donnees) {
        Object valeur = donnees.get("chaussettes");
        if (!(valeur instanceof List)) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "La liste de chaussettes est obligatoire");
        }
        List<Integer> ids = new ArrayList<>();
        for (Object element : (List<?>) valeur) {
            if (!(element instanceof Map)) {
                throw new ErreurMetier(ErreurMetier.Motif.INVALIDE,
                        "Chaque chaussette doit être un objet contenant un id");
            }
            Object id = ((Map<?, ?>) element).get("id");
            if (!(id instanceof Integer)) {
                throw new ErreurMetier(ErreurMetier.Motif.INVALIDE,
                        "L'id de chaque chaussette doit être un nombre entier");
            }
            ids.add((Integer) id);
        }
        return ids;
    }

    private int parseId(String texte) {
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Identifiant invalide : " + texte);
        }
    }
}