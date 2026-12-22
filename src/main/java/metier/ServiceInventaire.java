package metier;

import donnees.ChaussetteDAO;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class ServiceInventaire {
    private final DataSource dataSource;
    private final ChaussetteDAO chaussetteDAO;

    public ServiceInventaire(DataSource dataSource, ChaussetteDAO chaussetteDAO) {
        this.dataSource = dataSource;
        this.chaussetteDAO = chaussetteDAO;
    }

    public Chaussette ajouter(Chaussette c) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            return chaussetteDAO.insert(conn, c);
        }
    }

    public Chaussette modifier(int id, Chaussette nouvelles) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                verifierDisponible(conn, id);
                Chaussette modifiee = new Chaussette(id, nouvelles.getTaille(),
                        nouvelles.getCouleur(), nouvelles.getTissu(), nouvelles.getPrix());
                chaussetteDAO.update(conn, modifiee);
                conn.commit();
                return modifiee;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void supprimer(int id) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                verifierDisponible(conn, id);
                chaussetteDAO.delete(conn, id);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                // 23503 : la chaussette a été vendue entre la vérification et la suppression
                if ("23503".equals(e.getSQLState())) {
                    throw new ErreurMetier(ErreurMetier.Motif.DEJA_VENDUE,
                            "Chaussette déjà vendue (id " + id + ")");
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Chaussette> rechercherDisponibles(String couleur, String taille) throws SQLException {
        String c = (couleur == null || couleur.isBlank()) ? null : couleur;
        String t = (taille == null || taille.isBlank()) ? null : taille;

        try (Connection conn = dataSource.getConnection()) {
            return chaussetteDAO.rechercherDisponibles(conn, c, t);
        }
    }

    private void verifierDisponible(Connection conn, int id) throws SQLException {
        if (chaussetteDAO.findById(conn, id) == null) {
            throw new ErreurMetier(ErreurMetier.Motif.INTROUVABLE, "Chaussette introuvable (id " + id + ")");
        }
        if (chaussetteDAO.estVendue(conn, id)) {
            throw new ErreurMetier(ErreurMetier.Motif.DEJA_VENDUE, "Chaussette déjà vendue (id " + id + ")");
        }
    }
}