package cm.ndoumba.naissances;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Connexion et rôles, testés par de vraies requêtes HTTP avec cookies et jeton CSRF. */
@IntegrationTest
class ConnexionTests {

	static final String MOT_DE_PASSE = "un-mot-de-passe-long";

	static final AtomicInteger numero = new AtomicInteger();

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encodeur;

	@Value("${local.server.port}")
	int port;

	Navigateur navigateur;

	@BeforeEach
	void ouvrir() {
		navigateur = new Navigateur(port);
	}

	@Test
	void unParentSInscritSeConnectePuisSeDeconnecte() {
		String email = nouvelEmail();
		assertThat(inscrire(email.toUpperCase(), MOT_DE_PASSE).statusCode()).isEqualTo(201);
		assertThat(navigateur.connecter(email, MOT_DE_PASSE)).isEqualTo(204);

		var moi = navigateur.get("/api/auth/moi");
		assertThat(moi.statusCode()).isEqualTo(200);
		assertThat(moi.body()).contains(email, "\"role\":\"PARENT\"").doesNotContain("bcrypt", "motDePasseHash");

		assertThat(navigateur.post("/api/auth/deconnexion", "").statusCode()).isEqualTo(204);
		assertThat(navigateur.get("/api/auth/moi").statusCode()).isEqualTo(401);
	}

	@Test
	void personneNePeutSInscrireCommeAdministrateur() {
		String email = nouvelEmail();
		navigateur.post("/api/auth/inscription", """
				{"nom":"A","prenoms":"B","email":"%s","motDePasse":"%s","role":"ADMIN"}""".formatted(email, MOT_DE_PASSE));
		assertThat(jdbc.queryForList("SELECT role FROM utilisateur WHERE email = ?", String.class, email))
			.doesNotContain("ADMIN");
	}

	@Test
	void unEmailNeSertQuAUnSeulCompte() {
		String email = nouvelEmail();
		inscrire(email, MOT_DE_PASSE);
		var reponse = inscrire(email.toUpperCase(), MOT_DE_PASSE);
		assertThat(reponse.statusCode()).isEqualTo(409);
		assertThat(reponse.body()).contains("EMAIL_DEJA_UTILISE");
	}

	@ParameterizedTest
	@ValueSource(strings = { "tropcourt", "éééééééééééééééééééééééééééééééééééééé" })
	void unMotDePasseTropCourtOuTropLongEstRefuse(String motDePasse) {
		var reponse = inscrire(nouvelEmail(), motDePasse);
		assertThat(reponse.statusCode()).isEqualTo(400);
		assertThat(reponse.body()).contains("CHAMPS_INVALIDES", "\"motDePasse\"").doesNotContain(motDePasse);
	}

	@Test
	void leCookieDeSessionEstProtegeEtChangeALaConnexion() {
		String email = compte("PARENT");
		navigateur.connecter(email, MOT_DE_PASSE);
		var premier = navigateur.cookie("SESSION").orElseThrow();
		assertThat(premier.isHttpOnly()).isTrue();
		assertThat(navigateur.cookie("XSRF-TOKEN").orElseThrow().isHttpOnly()).isFalse();

		navigateur.connecter(email, MOT_DE_PASSE);
		assertThat(navigateur.cookie("SESSION").orElseThrow().getValue()).isNotEqualTo(premier.getValue());
	}

	@Test
	void uneRequeteSansJetonCsrfEstRefusee() {
		navigateur.connecter(compte("PARENT"), MOT_DE_PASSE);
		assertThat(navigateur.postSansJeton("/api/auth/deconnexion").statusCode()).isEqualTo(403);
		assertThat(navigateur.get("/api/auth/moi").statusCode()).isEqualTo(200);
	}

	@Test
	void unVisiteurNeCreePasDeSessionEnBase() {
		int avant = compterSessions();
		new Navigateur(port).get("/api/admin/utilisateurs");
		assertThat(compterSessions()).isEqualTo(avant);
	}

	@Test
	void unCompteEstBloqueApresCinqEchecs() {
		String email = compte("PARENT");
		for (int i = 0; i < 5; i++) {
			assertThat(navigateur.connecter(email, "mauvais")).isEqualTo(401);
		}
		assertThat(navigateur.connecter(email, MOT_DE_PASSE)).isEqualTo(401);

		jdbc.update("UPDATE utilisateur SET bloque_jusqu_a = now() - interval '1 second' WHERE email = ?", email);
		assertThat(navigateur.connecter(email, MOT_DE_PASSE)).isEqualTo(204);
	}

	@Test
	void uneConnexionReussieRemetLesEchecsAZero() {
		String email = compte("PARENT");
		for (int i = 0; i < 8; i++) {
			navigateur.connecter(email, "mauvais");
			if (i == 3) {
				assertThat(navigateur.connecter(email, MOT_DE_PASSE)).isEqualTo(204);
			}
		}
		assertThat(navigateur.connecter(email, MOT_DE_PASSE)).isEqualTo(204);
	}

	@ParameterizedTest
	@CsvSource({ "PARENT,403", "AGENT,403", "OFFICIER,403", "ADMIN,200" })
	void seulLAdministrateurGereLesComptes(String role, int attendu) {
		navigateur.connecter(compte(role), MOT_DE_PASSE);
		assertThat(navigateur.get("/api/admin/utilisateurs").statusCode()).isEqualTo(attendu);
	}

	@Test
	void lAdministrateurRetrouveUnCompteParEmail() {
		String cherche = compte("PARENT");
		navigateur.connecter(compte("ADMIN"), MOT_DE_PASSE);
		assertThat(navigateur.get("/api/admin/utilisateurs?recherche=" + cherche).body()).contains(cherche,
				"\"total\":1");
		assertThat(navigateur.get("/api/admin/utilisateurs?recherche=personne-de-ce-nom").body())
			.contains("\"total\":0");
	}

	@Test
	void unCompteCreeParLAdministrateurDoitChangerSonMotDePasse() {
		navigateur.connecter(compte("ADMIN"), MOT_DE_PASSE);
		String email = nouvelEmail();
		var creation = navigateur.post("/api/admin/utilisateurs", """
				{"nom":"Test","prenoms":"Admin","email":"%s","role":"ADMIN"}""".formatted(email));
		assertThat(creation.statusCode()).isEqualTo(201);
		String provisoire = extraire(creation.body(), "\"motDePasseProvisoire\":\"([^\"]+)\"");

		var nouveau = new Navigateur(port);
		assertThat(nouveau.connecter(email, provisoire)).isEqualTo(204);
		assertThat(nouveau.get("/api/auth/moi").body()).contains("\"motDePasseProvisoire\":true");
		assertThat(nouveau.get("/api/admin/utilisateurs").statusCode()).isEqualTo(403);

		assertThat(changerMotDePasse(nouveau, "faux", MOT_DE_PASSE)).isEqualTo(400);
		assertThat(changerMotDePasse(nouveau, provisoire, provisoire)).isEqualTo(400);
		assertThat(changerMotDePasse(nouveau, provisoire, MOT_DE_PASSE)).isEqualTo(204);
		assertThat(nouveau.get("/api/auth/moi").statusCode()).isEqualTo(401);
		assertThat(nouveau.connecter(email, MOT_DE_PASSE)).isEqualTo(204);
		assertThat(nouveau.get("/api/admin/utilisateurs").statusCode()).isEqualTo(200);
	}

	@ParameterizedTest
	@CsvSource({ "PARENT,true,204", "ADMIN,false,401" })
	void changerUnAccesDeconnecteImmediatement(String role, boolean actif, int reconnexion) {
		String email = compte("ADMIN");
		var autre = new Navigateur(port);
		autre.connecter(email, MOT_DE_PASSE);
		assertThat(autre.get("/api/admin/utilisateurs").statusCode()).isEqualTo(200);

		navigateur.connecter(compte("ADMIN"), MOT_DE_PASSE);
		var reponse = navigateur.put("/api/admin/utilisateurs/" + id(email) + "/acces",
				"{\"role\":\"%s\",\"actif\":%s}".formatted(role, actif));
		assertThat(reponse.statusCode()).isEqualTo(200);

		assertThat(autre.get("/api/admin/utilisateurs").statusCode()).isEqualTo(401);
		assertThat(autre.connecter(email, MOT_DE_PASSE)).isEqualTo(reconnexion);
	}

	@Test
	void reinitialiserRemplaceLAncienMotDePasse() {
		String email = compte("PARENT");
		navigateur.connecter(compte("ADMIN"), MOT_DE_PASSE);
		var reponse = navigateur.post("/api/admin/utilisateurs/" + id(email) + "/mot-de-passe-provisoire", "");
		String provisoire = extraire(reponse.body(), "\"motDePasseProvisoire\":\"([^\"]+)\"");

		var parent = new Navigateur(port);
		assertThat(parent.connecter(email, MOT_DE_PASSE)).isEqualTo(401);
		assertThat(parent.connecter(email, provisoire)).isEqualTo(204);
	}

	@Test
	void unAdministrateurNeModifiePasSonPropreAcces() {
		String email = compte("ADMIN");
		navigateur.connecter(email, MOT_DE_PASSE);
		var reponse = navigateur.put("/api/admin/utilisateurs/" + id(email) + "/acces",
				"{\"role\":\"PARENT\",\"actif\":true}");
		assertThat(reponse.statusCode()).isEqualTo(409);
	}

	@Test
	void uneMauvaiseRequeteNeProvoquePasDErreurServeur() {
		navigateur.connecter(compte("ADMIN"), MOT_DE_PASSE);
		assertThat(List.of(navigateur.get("/api/admin/utilisateurs?page=-1").statusCode(),
				navigateur.post("/api/admin/utilisateurs", "{\"role\":\"ROI\"}").statusCode(),
				navigateur.put("/api/admin/utilisateurs/0/acces", "{\"role\":\"AGENT\",\"actif\":true}").statusCode()))
			.containsExactly(400, 400, 404);
	}

	@Test
	void lePremierAdministrateurEstCreeAuDemarrageAvecUnMotDePasseProvisoire() {
		assertThat(navigateur.connecter("admin@exemple.test", IntegrationTest.MOT_DE_PASSE_ADMIN)).isEqualTo(204);
		assertThat(navigateur.get("/api/auth/moi").body()).contains("\"role\":\"ADMIN\"",
				"\"motDePasseProvisoire\":true");
	}

	private HttpResponse<String> inscrire(String email, String motDePasse) {
		return navigateur.post("/api/auth/inscription", """
				{"nom":"Test","prenoms":"Parent","email":"%s","telephone":"+237600000000","motDePasse":"%s"}"""
			.formatted(email, motDePasse));
	}

	private static int changerMotDePasse(Navigateur n, String actuel, String nouveau) {
		return n.post("/api/auth/mot-de-passe", "{\"actuel\":\"%s\",\"nouveau\":\"%s\"}".formatted(actuel, nouveau))
			.statusCode();
	}

	private String compte(String role) {
		String email = nouvelEmail();
		jdbc.update("""
				INSERT INTO utilisateur (nom, prenoms, email, mot_de_passe_hash, role)
				VALUES ('Test', 'Test', ?, ?, ?)""", email, encodeur.encode(MOT_DE_PASSE), role);
		return email;
	}

	private long id(String email) {
		return jdbc.queryForObject("SELECT id FROM utilisateur WHERE email = ?", Long.class, email);
	}

	private int compterSessions() {
		return jdbc.queryForObject("SELECT count(*) FROM spring_session", Integer.class);
	}

	private static String nouvelEmail() {
		return "compte" + numero.incrementAndGet() + "@exemple.test";
	}

	private static String extraire(String texte, String motif) {
		var resultat = Pattern.compile(motif).matcher(texte);
		assertThat(resultat.find()).as(texte).isTrue();
		return resultat.group(1);
	}

}
