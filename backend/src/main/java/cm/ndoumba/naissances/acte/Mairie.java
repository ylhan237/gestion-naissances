package cm.ndoumba.naissances.acte;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.mairie")
record Mairie(String commune, String region, String departement, String arrondissement) {
}
