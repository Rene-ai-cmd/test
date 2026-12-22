package donnees;

import metier.Chaussette;
import metier.Vente;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;


public class VenteDAO {

    public Vente insert(Connection conn, Vente v) throws SQLException {
        String sql = "INSERT INTO ventes (date_vente, client) VALUES (?, ?)";

        int id;
        try (PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setDate(1, java.sql.Date.valueOf(v.getDate()));
            stmt.setString(2, v.getClient());
            stmt.executeUpdate();

            try (ResultSet cles = stmt.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new SQLException("Impossible de récupérer l'id de la vente");
                }
                id = cles.getInt(1);
            }
        }

        ajouterChaussettes(conn, id, v.getChaussettes());
        return new Vente(id, v.getDate(), v.getClient(), v.getChaussettes());
    }


    public void ajouterChaussettes(Connection conn, int venteId, Set<Chaussette> chaussettes) throws SQLException {
        String sql = "INSERT INTO vente_chaussettes (vente_id, chaussette_id) VALUES (?, ?)";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (Chaussette c : chaussettes) {
                stmt.setInt(1, venteId);
                stmt.setInt(2, c.getId());
                stmt.addBatch();
            }
            stmt.executeBatch();
        }
    }


    public Vente findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, date_vente, client FROM ventes WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                LocalDate date = rs.getDate("date_vente").toLocalDate();
                String client = rs.getString("client");
                Set<Chaussette> chaussettes = findChaussettes(conn, id);
                return new Vente(id, date, client, chaussettes);
            }
        }
    }


    public List<Vente> findAll(Connection conn) throws SQLException {

        List<Integer> ids = new ArrayList<>();
        try (PreparedStatement stmt = conn.prepareStatement("SELECT id FROM ventes ORDER BY id");
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt("id"));
            }
        }

        List<Vente> ventes = new ArrayList<>();
        for (int id : ids) {
            ventes.add(findById(conn, id));
        }
        return ventes;
    }


    public int delete(Connection conn, int id) throws SQLException {
        String sql = "DELETE FROM ventes WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate();
        }
    }


    private Set<Chaussette> findChaussettes(Connection conn, int venteId) throws SQLException {
        String sql = "SELECT c.id, c.taille, c.couleur, c.tissu, c.prix "
                + "FROM chaussettes c "
                + "INNER JOIN vente_chaussettes vc ON vc.chaussette_id = c.id "
                + "WHERE vc.vente_id = ? "
                + "ORDER BY c.id";

        Set<Chaussette> chaussettes = new LinkedHashSet<>();
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, venteId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    chaussettes.add(new Chaussette(
                            rs.getInt("id"),
                            rs.getString("taille"),
                            rs.getString("couleur"),
                            rs.getString("tissu"),
                            rs.getDouble("prix")));
                }
            }
        }
        return chaussettes;
    }
}