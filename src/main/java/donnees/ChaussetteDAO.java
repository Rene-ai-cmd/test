package donnees;

import metier.Chaussette;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ChaussetteDAO {
    public Chaussette insert(Connection conn, Chaussette c) throws SQLException {
        String sql = "INSERT INTO chaussettes (taille, couleur, tissu, prix) VALUES (?, ?, ?, ?)";

        try (PreparedStatement stm = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            stm.setString(1, c.getTaille());
            stm.setString(2, c.getCouleur());
            stm.setString(3, c.getTissu());
            stm.setDouble(4, c.getPrix());
            stm.executeUpdate();

            try (ResultSet cles = stm.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw  new SQLException("id de la chaussette non reçu");
                }
                int id = cles.getInt(1);
                return new Chaussette(id, c.getTaille(), c.getCouleur(), c.getTissu(), c.getPrix());
            }

        }

    }

    public  Chaussette findById(Connection conn, int id) throws SQLException {
        String sql = "SELECT id, taille, couleur, tissu, prix FROM chaussettes WHERE id = ?";

        try (PreparedStatement stm = conn.prepareStatement(sql)) {
            stm.setInt(1, id);
            try (ResultSet rs = stm.executeQuery()) {
                if (!rs.next()) {
                    return  null;
                }
                return lireChaussette(rs);
            }
        }
    }

    public List<Chaussette> rechercherDisponibles(Connection conn, String couleur, String taille) throws SQLException {
        String sql = "SELECT id, taille, couleur, tissu, prix FROM chaussettes c "
                + "WHERE NOT EXISTS (SELECT 1 FROM vente_chaussettes vc WHERE vc.chaussette_id = c.id) "
                + "AND (? IS NULL OR LOWER(c.couleur) = LOWER(?)) "
                + "AND (? IS NULL OR LOWER(c.taille) = LOWER(?)) "
                + "ORDER BY c.id";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, couleur);
            stmt.setString(2, couleur);
            stmt.setString(3, taille);
            stmt.setString(4, taille);

            List<Chaussette> resultat = new ArrayList<>();
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    resultat.add(lireChaussette(rs));
                }
            }
            return resultat;
        }
    }


    public int update(Connection conn, Chaussette c) throws SQLException {
        String sql = "UPDATE chaussettes SET taille = ?, couleur = ?, tissu = ?, prix = ? WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, c.getTaille());
            stmt.setString(2, c.getCouleur());
            stmt.setString(3, c.getTissu());
            stmt.setDouble(4, c.getPrix());
            stmt.setInt(5, c.getId());
            return stmt.executeUpdate();
        }
    }


    public int delete(Connection conn, int id) throws SQLException {
        String sql = "DELETE FROM chaussettes WHERE id = ?";

        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate();
        }
    }

    private Chaussette lireChaussette(ResultSet rs) throws SQLException {
        return new Chaussette(
                rs.getInt("id"),
                rs.getString("taille"),
                rs.getString("couleur"),
                rs.getString("tissu"),
                rs.getDouble("prix"));
    }

    public boolean estVendue(Connection conn, int id) throws SQLException {

        String sql = "SELECT 1 FROM vente_chaussettes WHERE chaussette_id = ?";
        try (PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }

    }
}
