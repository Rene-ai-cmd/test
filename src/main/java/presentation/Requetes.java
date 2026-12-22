package presentation;

import java.util.List;

public class Requetes {

    public static class ChaussetteRequete {
        private String taille;
        private String couleur;
        private String tissu;
        private Double prix;

        public ChaussetteRequete() {
        }

        public String getTaille() {
            return taille;
        }

        public void setTaille(String taille) {
            this.taille = taille;
        }

        public String getCouleur() {
            return couleur;
        }

        public void setCouleur(String couleur) {
            this.couleur = couleur;
        }

        public String getTissu() {
            return tissu;
        }

        public void setTissu(String tissu) {
            this.tissu = tissu;
        }

        public Double getPrix() {
            return prix;
        }

        public void setPrix(Double prix) {
            this.prix = prix;
        }
    }

    public static class ReferenceChaussette {
        private Integer id;

        public ReferenceChaussette() {
        }

        public Integer getId() {
            return id;
        }

        public void setId(Integer id) {
            this.id = id;
        }
    }

    public static class VenteRequete {
        private String client;
        private List<ReferenceChaussette> chaussettes;

        public VenteRequete() {
        }

        public String getClient() {
            return client;
        }

        public void setClient(String client) {
            this.client = client;
        }

        public List<ReferenceChaussette> getChaussettes() {
            return chaussettes;
        }

        public void setChaussettes(List<ReferenceChaussette> chaussettes) {
            this.chaussettes = chaussettes;
        }
    }
}