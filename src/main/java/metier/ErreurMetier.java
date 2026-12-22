package metier;

public class ErreurMetier extends RuntimeException {

    public enum Motif {
        INVALIDE,
        INTROUVABLE,
        DEJA_VENDUE
    }

    private final Motif motif;

    public ErreurMetier(Motif motif, String message) {
        super(message);
        this.motif = motif;
    }

    public Motif getMotif() {
        return motif;
    }
}