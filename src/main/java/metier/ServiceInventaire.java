package metier;

import donnees.ChaussetteDAO;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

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

    public Optional<Chaussette> modifier(int id, Chaussette nouvelles) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!verifierDisponible(conn, id)) {
                    conn.rollback();
                    return Optional.empty();
                }
                Chaussette modifiee = new Chaussette(id, nouvelles.getTaille(),
                        nouvelles.getCouleur(), nouvelles.getTissu(), nouvelles.getPrix());
                chaussetteDAO.update(conn, modifiee);
                conn.commit();
                return Optional.of(modifiee);
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean supprimer(int id) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (!verifierDisponible(conn, id)) {
                    conn.rollback();
                    return false;
                }
                chaussetteDAO.delete(conn, id);
                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
//
                if ("23503".equals(e.getSQLState())) {
                    throw new IllegalStateException("Chaussette déjà vendue (id " + id + ")");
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

    private boolean verifierDisponible(Connection conn, int id) throws SQLException {
        if (chaussetteDAO.findById(conn, id) == null) {
            return false;
        }
        if (chaussetteDAO.estVendue(conn, id)) {
            throw new IllegalStateException("Chaussette déjà vendue (id " + id + ")");
        }
        return true;
    }
}