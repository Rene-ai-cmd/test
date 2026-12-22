package metier;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;

public class Vente {
    private final int id;
    private final LocalDate date;
    private final String client;
    private final Set<Chaussette> chaussettes;

    public Vente(int id, LocalDate date, String client, Set<Chaussette> chaussettes) {
        if (date == null) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Il faut mettre la date");
        }
        if (client == null || client.isBlank()) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Il faut mettre le client");
        }
        if (chaussettes == null) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Il faut mettre les chaussettes");
        }

        this.id = id;
        this.date = date;
        this.client = client;
        this.chaussettes = new LinkedHashSet<>(chaussettes);
    }

    public int getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getClient() {
        return client;
    }

    public Set<Chaussette> getChaussettes() {
        return chaussettes;
    }

    public double getTotal() {
        double total = 0;
        for (Chaussette c : chaussettes) {
            total += c.getPrix();
        }
        return total;
    }
}