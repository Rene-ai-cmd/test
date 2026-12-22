package presentation;

import com.sun.net.httpserver.HttpServer;
import com.zaxxer.hikari.HikariDataSource;
import donnees.ChaussetteDAO;
import donnees.ConfigurationBD;
import donnees.InitialisationBD;
import donnees.VenteDAO;
import metier.ServiceInventaire;
import metier.ServiceVente;

import java.net.InetSocketAddress;

public class App {

    private static final int PORT = 8000;

    public static void main(String[] args) throws Exception {
        HikariDataSource dataSource = ConfigurationBD.creerDataSource();
        new InitialisationBD(dataSource).initialiser();

        ChaussetteDAO chaussetteDAO = new ChaussetteDAO();
        VenteDAO venteDAO = new VenteDAO();
        ServiceInventaire serviceInventaire = new ServiceInventaire(dataSource, chaussetteDAO);
        ServiceVente serviceVente = new ServiceVente(dataSource, chaussetteDAO, venteDAO);

        HttpServer serveur = HttpServer.create(new InetSocketAddress(PORT), 0);
        serveur.createContext("/chaussettes", new ChaussetteHttpHandler(serviceInventaire));
        serveur.createContext("/ventes", new VenteHttpHandler(serviceVente));
        serveur.setExecutor(null);
        serveur.start();

        System.out.println("http://localhost:8000/chaussettes");
        System.out.println("http://localhost:8000/ventes");
    }
}