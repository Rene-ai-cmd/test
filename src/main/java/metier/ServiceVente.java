package metier;

import donnees.ChaussetteDAO;
import donnees.VenteDAO;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ServiceVente {

    private final DataSource dataSource;
    private final ChaussetteDAO chaussetteDAO;
    private final VenteDAO venteDAO;

    public ServiceVente(DataSource dataSource, ChaussetteDAO chaussetteDAO, VenteDAO venteDAO) {
        this.dataSource = dataSource;
        this.chaussetteDAO = chaussetteDAO;
        this.venteDAO = venteDAO;
    }

    public Optional<Vente> creerVente(String client, List<Integer> idsChaussettes) throws SQLException {
        verifierIdsUniques(idsChaussettes);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Optional<Set<Chaussette>> chaussettes = chargerDisponibles(conn, idsChaussettes);
                if (chaussettes.isEmpty()) {
                    conn.rollback();
                    return Optional.empty();
                }
                Vente creee = venteDAO.insert(conn, new Vente(0, LocalDate.now(), client, chaussettes.get()));
                conn.commit();
                return Optional.of(creee);
            } catch (SQLException e) {
                conn.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new IllegalStateException("Une chaussette a déjà été vendue");
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public Optional<Vente> ajouterChaussettes(int venteId, List<Integer> idsChaussettes) throws SQLException {
        verifierIdsUniques(idsChaussettes);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (venteDAO.findById(conn, venteId) == null) {
                    conn.rollback();
                    return Optional.empty();
                }
                Optional<Set<Chaussette>> chaussettes = chargerDisponibles(conn, idsChaussettes);
                if (chaussettes.isEmpty()) {
                    conn.rollback();
                    return Optional.empty();
                }
                venteDAO.ajouterChaussettes(conn, venteId, chaussettes.get());
                Vente miseAJour = venteDAO.findById(conn, venteId);
                conn.commit();
                return Optional.of(miseAJour);
            } catch (SQLException e) {
                conn.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new IllegalStateException("Une chaussette a déjà été vendue");
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean annuler(int venteId) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (venteDAO.findById(conn, venteId) == null) {
                    conn.rollback();
                    return false;
                }
                venteDAO.delete(conn, venteId);
                conn.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public List<Vente> listerVentes() throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            return venteDAO.findAll(conn);
        }
    }

    private Optional<Set<Chaussette>> chargerDisponibles(Connection conn, List<Integer> ids) throws SQLException {
        Set<Chaussette> resultat = new LinkedHashSet<>();
        for (int id : ids) {
            Chaussette c = chaussetteDAO.findById(conn, id);
            if (c == null) {
                return Optional.empty();
            }
            if (chaussetteDAO.estVendue(conn, id)) {
                throw new IllegalStateException("Chaussette déjà vendue (id " + id + ")");
            }
            resultat.add(c);
        }
        return Optional.of(resultat);
    }

    private void verifierIdsUniques(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("Il faut au moins une chaussette");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("Une chaussette ne peut pas apparaître deux fois");
        }
    }
}