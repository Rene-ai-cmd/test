package metier;

import java.util.Set;

public class Chaussette {
    private static final Set<String> TAILLES_VALIDES = Set.of("petit", "medium", "grand");

    private final int id;
    private final String taille;
    private final String couleur;
    private final String tissu;
    private final double prix;

    public Chaussette(int id, String taille, String couleur, String tissu, double prix) {
        if (taille == null || !TAILLES_VALIDES.contains(taille)) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "taille non valide !");
        }
        if (couleur == null || couleur.isBlank()) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "couleur non valide !");
        }
        if (tissu == null || tissu.isBlank()) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "tissu non valide !");
        }
        if (prix <= 0) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "prix non valide !");
        }

        this.id = id;
        this.taille = taille;
        this.couleur = couleur;
        this.tissu = tissu;
        this.prix = prix;
    }

    public int getId() {
        return id;
    }

    public String getTaille() {
        return taille;
    }

    public String getCouleur() {
        return couleur;
    }

    public String getTissu() {
        return tissu;
    }

    public double getPrix() {
        return prix;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Chaussette)) {
            return false;
        }
        return id == ((Chaussette) o).id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }
}