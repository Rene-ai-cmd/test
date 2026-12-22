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

    public Vente creerVente(String client, List<Integer> idsChaussettes) throws SQLException {
        verifierIdsUniques(idsChaussettes);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                Set<Chaussette> chaussettes = chargerDisponibles(conn, idsChaussettes);
                Vente creee = venteDAO.insert(conn, new Vente(0, LocalDate.now(), client, chaussettes));
                conn.commit();
                return creee;
            } catch (SQLException e) {
                conn.rollback();
                // 23505 : une chaussette a été vendue entre la vérification et l'insertion
                if ("23505".equals(e.getSQLState())) {
                    throw new ErreurMetier(ErreurMetier.Motif.DEJA_VENDUE, "Une chaussette a déjà été vendue");
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public Vente ajouterChaussettes(int venteId, List<Integer> idsChaussettes) throws SQLException {
        verifierIdsUniques(idsChaussettes);

        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (venteDAO.findById(conn, venteId) == null) {
                    throw new ErreurMetier(ErreurMetier.Motif.INTROUVABLE, "Vente introuvable (id " + venteId + ")");
                }
                Set<Chaussette> chaussettes = chargerDisponibles(conn, idsChaussettes);
                venteDAO.ajouterChaussettes(conn, venteId, chaussettes);
                Vente miseAJour = venteDAO.findById(conn, venteId);
                conn.commit();
                return miseAJour;
            } catch (SQLException e) {
                conn.rollback();
                if ("23505".equals(e.getSQLState())) {
                    throw new ErreurMetier(ErreurMetier.Motif.DEJA_VENDUE, "Une chaussette a déjà été vendue");
                }
                throw e;
            } catch (RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void annuler(int venteId) throws SQLException {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (venteDAO.findById(conn, venteId) == null) {
                    throw new ErreurMetier(ErreurMetier.Motif.INTROUVABLE, "Vente introuvable (id " + venteId + ")");
                }
                venteDAO.delete(conn, venteId);
                conn.commit();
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

    private Set<Chaussette> chargerDisponibles(Connection conn, List<Integer> ids) throws SQLException {
        Set<Chaussette> resultat = new LinkedHashSet<>();
        for (int id : ids) {
            Chaussette c = chaussetteDAO.findById(conn, id);
            if (c == null) {
                throw new ErreurMetier(ErreurMetier.Motif.INTROUVABLE, "Chaussette introuvable (id " + id + ")");
            }
            if (chaussetteDAO.estVendue(conn, id)) {
                throw new ErreurMetier(ErreurMetier.Motif.DEJA_VENDUE, "Chaussette déjà vendue (id " + id + ")");
            }
            resultat.add(c);
        }
        return resultat;
    }

    private void verifierIdsUniques(List<Integer> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Il faut au moins une chaussette");
        }
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ErreurMetier(ErreurMetier.Motif.INVALIDE, "Une chaussette ne peut pas apparaître deux fois");
        }
    }
}