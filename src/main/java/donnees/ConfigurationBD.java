package donnees;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;


public class ConfigurationBD {
    public static  final  String URL = "jdbc:h2:./data/hautlesbas";

    public static HikariDataSource creerDataSource() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(URL);
        config.setUsername("sa");
        config.setPassword("");
        config.setMaximumPoolSize(10);
        config.setPoolName("PoolHautLesBas");
        return new HikariDataSource(config);
    }
}
