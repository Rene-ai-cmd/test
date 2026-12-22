package donnees;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class InitialisationBD {

    private final DataSource dataSource;

    public InitialisationBD(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void initialiser() throws SQLException {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS chaussettes ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "taille VARCHAR(20) NOT NULL, "
                    + "couleur VARCHAR(50) NOT NULL, "
                    + "tissu VARCHAR(50) NOT NULL, "
                    + "prix DOUBLE NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS ventes ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "date_vente DATE NOT NULL, "
                    + "client VARCHAR(100) NOT NULL)");

            stmt.execute("CREATE TABLE IF NOT EXISTS vente_chaussettes ("
                    + "vente_id INT NOT NULL, "
                    + "chaussette_id INT NOT NULL PRIMARY KEY, "
                    + "FOREIGN KEY (vente_id) REFERENCES ventes(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (chaussette_id) REFERENCES chaussettes(id))");
        }
    }
}