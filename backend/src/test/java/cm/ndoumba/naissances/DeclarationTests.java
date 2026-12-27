package cm.ndoumba.naissances;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Parcours d'une déclaration, du brouillon du parent à la décision de l'officier. */
@IntegrationTest
class DeclarationTests {

	static final byte[] PDF = "%PDF-1.7 fictif".getBytes(StandardCharsets.UTF_8);

	static final String MERE = identite("Mbarga", "1998-04-12");

	static final String PERE = identite("Essomba", "1995-01-30");

	static final AtomicInteger numero = new AtomicInteger();

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PasswordEncoder encodeur;

	@Value("${local.server.port}")
	int port;

	Navigateur parent;

	Navigateur agent;

	Navigateur officier;

	@BeforeEach
	void connecter() {
		parent = connecte("PARENT");
		agent = connecte("AGENT");
		officier = connecte("OFFICIER");
	}

	@Test
	void parcoursCompletAvecUneCorrection() {
		long id = creer(parent, complet(aujourdhui()));
		joindrePieces(parent, id);

		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
		assertThat(agir(agent, id, "PRENDRE_EN_CHARGE", null).statusCode()).isEqualTo(200);
		assertThat(agir(agent, id, "DEMANDER_CORRECTION", "  ").body()).contains("MOTIF_OBLIGATOIRE");
		assertThat(agir(agent, id, "DEMANDER_CORRECTION", "Prénom illisible").statusCode()).isEqualTo(200);

		var vuParent = parent.get("/api/declarations/" + id).body();
		assertThat(vuParent).contains("Prénom illisible");
		assertThat(JsonPath.<List<Object>>read(vuParent, "$.historique[*].auteur")).containsOnlyNulls();
		assertThat(JsonPath.<List<String>>read(vuParent, "$.actions")).containsExactly("SOUMETTRE");

		assertThat(modifier(parent, id, complet(aujourdhui()).replace("Awa", "Awa Grâce")).statusCode()).isEqualTo(200);
		agir(parent, id, "SOUMETTRE", null);
		agir(agent, id, "PRENDRE_EN_CHARGE", null);
		assertThat(agir(agent, id, "TRANSMETTRE", null).statusCode()).isEqualTo(200);
		assertThat(agir(officier, id, "REJETER", "Certificat non conforme").statusCode()).isEqualTo(200);

		var fin = agent.get("/api/declarations/" + id).body();
		assertThat(JsonPath.<List<String>>read(fin, "$.historique[*].nouveau")).containsExactly("BROUILLON", "SOUMISE",
				"EN_VERIFICATION", "A_CORRIGER", "SOUMISE", "EN_VERIFICATION", "TRANSMISE", "REJETEE");
		assertThat(JsonPath.<String>read(fin, "$.contenu.enfant.prenoms")).isEqualTo("Awa Grâce");
		assertThat(JsonPath.<List<Object>>read(fin, "$.actions")).isEmpty();
	}

	@Test
	void lHeureEtLaDateSontConserveesExactement() {
		long id = creer(parent, complet(aujourdhui()));
		assertThat(jdbc.queryForObject("SELECT heure_naissance::text || ' ' || date_naissance::text FROM declaration WHERE id = ?",
				String.class, id))
			.isEqualTo("06:30:00 " + aujourdhui());
		String vue = parent.get("/api/declarations/" + id).body();
		assertThat(JsonPath.<String>read(vue, "$.contenu.enfant.heureNaissance")).startsWith("06:30");
	}

	@Test
	void unBrouillonIncompletSEnregistreMaisNePartPas() {
		long id = creer(parent, "{\"enfant\":{\"prenoms\":\"Awa\"}}");
		var refus = agir(parent, id, "SOUMETTRE", null);
		assertThat(refus.statusCode()).isEqualTo(400);
		assertThat(refus.body()).contains("DECLARATION_INCOMPLETE", "enfant.nom", "mere.nom", "pereDeclare",
				"pieces.CERTIFICAT_NAISSANCE", "pieces.PIECE_IDENTITE_MERE").doesNotContain("pere.nom");
	}

	@ParameterizedTest
	@CsvSource({ "90,200", "91,409" })
	void leDelaiLegalEstDeQuatreVingtDixJours(int jours, int attendu) {
		long id = creer(parent, complet(aujourdhui().minusDays(jours)));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(attendu);
	}

	@Test
	void uneNaissanceFutureEstRefusee() {
		long id = creer(parent, complet(aujourdhui().plusDays(1)));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).body()).contains("Dans le futur");
	}

	@Test
	void lePereNEstNommeQueSIlEstDeclare() {
		String sansPere = complet(aujourdhui()).replace("\"pereDeclare\":false", "\"pereDeclare\":false,\"pere\":" + PERE);
		assertThat(parent.post("/api/declarations", sansPere).body()).contains("PERE_NON_DECLARE");

		long id = creer(parent, sansPere.replace("\"pereDeclare\":false", "\"pereDeclare\":true"));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).body()).contains("pieces.PIECE_IDENTITE_PERE")
			.doesNotContain("pere.nom");
		joindre(parent, id, "PIECE_IDENTITE_PERE", "pere.pdf", PDF);
		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
	}

	@Test
	void unParentNeVoitQueSesDeclarations() {
		long id = creer(parent, complet(aujourdhui()));
		long piece = joindre(parent, id, "AUTRE", "a.pdf", PDF);
		var autre = connecte("PARENT");
		assertThat(autre.get("/api/declarations/" + id).statusCode()).isEqualTo(404);
		assertThat(autre.get("/api/declarations/" + id + "/pieces/" + piece).statusCode()).isEqualTo(404);
		assertThat(autre.supprimer("/api/declarations/" + id + "/pieces/" + piece).statusCode()).isEqualTo(404);
		assertThat(modifier(autre, id, "{}", 0).statusCode()).isEqualTo(404);
		assertThat(JsonPath.<Integer>read(autre.get("/api/declarations").body(), "$.total")).isZero();
		assertThat(JsonPath.<Integer>read(parent.get("/api/declarations").body(), "$.total")).isEqualTo(1);
	}

	@Test
	void laMairieNeVoitPasLesBrouillonsDesParents() {
		long id = creer(parent, complet(aujourdhui()));
		assertThat(agent.get("/api/declarations/" + id).statusCode()).isEqualTo(404);
		assertThat(idsListes(agent)).doesNotContain((int) id);

		joindrePieces(parent, id);
		agir(parent, id, "SOUMETTRE", null);
		assertThat(agent.get("/api/declarations/" + id).statusCode()).isEqualTo(200);
		assertThat(officier.get("/api/declarations/" + id).statusCode()).isEqualTo(404);
		assertThat(connecte("ADMIN").get("/api/declarations").statusCode()).isEqualTo(403);
	}

	@Test
	void chaqueRoleResteDansSonPerimetre() {
		long id = soumise();
		assertThat(agir(parent, id, "PRENDRE_EN_CHARGE", null).statusCode()).isEqualTo(403);
		assertThat(modifier(agent, id, complet(aujourdhui())).statusCode()).isEqualTo(403);
		assertThat(modifier(parent, id, complet(aujourdhui())).body()).contains("NON_MODIFIABLE");
		assertThat(agir(agent, id, "TRANSMETTRE", null).body()).contains("ACTION_IMPOSSIBLE");
		agir(agent, id, "PRENDRE_EN_CHARGE", null);
		agir(agent, id, "TRANSMETTRE", null);
		assertThat(agir(agent, id, "REJETER", "Non").statusCode()).isEqualTo(403);
		assertThat(officier.post("/api/declarations", "{}").statusCode()).isEqualTo(403);
	}

	@Test
	void unAgentSaisitAuGuichetEtSesCollequesPeuventContinuer() {
		long id = creer(agent, complet(aujourdhui()));
		assertThat(agent.get("/api/declarations/" + id).body()).contains("GUICHET");
		var collegue = connecte("AGENT");
		joindrePieces(collegue, id);
		assertThat(agir(collegue, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
	}

	@Test
	void uneModificationSurUneVersionPerimeeEstRefusee() {
		long id = creer(parent, complet(aujourdhui()));
		long version = version(parent, id);
		// Seule la profession de la mère change : la version doit quand même avancer
		assertThat(modifier(parent, id, complet(aujourdhui()).replace("Commerçante", "Infirmière"), version).statusCode())
			.isEqualTo(200);
		assertThat(modifier(parent, id, complet(aujourdhui()), version).body()).contains("VERSION_PERIMEE");
	}

	@Test
	void deuxAgentsNePrennentPasLeMemeDossier() {
		long id = soumise();
		var collegue = connecte("AGENT");
		long version = version(agent, id);
		var essais = Stream.of(agent, collegue)
			.map(n -> CompletableFuture.supplyAsync(() -> agir(n, id, "PRENDRE_EN_CHARGE", null, version).statusCode()))
			.toList();
		assertThat(essais.stream().map(CompletableFuture::join)).containsExactlyInAnyOrder(200, 409);
	}

	@Test
	void uneCorrectionNePeutPasViderLeDossier() {
		long id = soumise();
		agir(agent, id, "PRENDRE_EN_CHARGE", null);
		agir(agent, id, "DEMANDER_CORRECTION", "À revoir");
		assertThat(modifier(parent, id, "{}").body()).contains("DECLARATION_INCOMPLETE");
	}

	@Test
	void unePieceSeTelechargeALIdentiquePuisSeSupprime() throws Exception {
		long id = creer(parent, "{}");
		long piece = joindre(parent, id, "AUTRE", "../../été.pdf", PDF);
		String chemin = "/api/declarations/" + id + "/pieces/" + piece;
		var reponse = parent.get(chemin);
		assertThat(reponse.body()).isEqualTo(new String(PDF, StandardCharsets.UTF_8));
		assertThat(reponse.headers().firstValue("Content-Disposition")).hasValueSatisfying(
				d -> assertThat(d).startsWith("attachment").doesNotContain(".."));
		assertThat(reponse.headers().firstValue("X-Content-Type-Options")).hasValue("nosniff");

		var fichier = Path.of("target/pieces-test", jdbc
			.queryForObject("SELECT cle_stockage FROM piece_jointe WHERE id = ?", String.class, piece));
		assertThat(fichier).exists();
		Files.writeString(fichier, "%PDF-1.7 modifié");
		assertThat(parent.get(chemin).statusCode()).isEqualTo(500);

		assertThat(parent.supprimer(chemin).statusCode()).isEqualTo(204);
		assertThat(fichier).doesNotExist();
		assertThat(parent.get(chemin).statusCode()).isEqualTo(404);
	}

	@ParameterizedTest
	@ValueSource(strings = { "<script>alert(1)</script>", "" })
	void unFauxPdfEstRefuse(String contenu) {
		long id = creer(parent, "{}");
		var reponse = parent.envoyerFichier("/api/declarations/" + id + "/pieces?type=AUTRE", "vrai.pdf",
				contenu.getBytes(StandardCharsets.UTF_8));
		assertThat(reponse.statusCode()).isEqualTo(415);
	}

	@Test
	void unFichierDePlusDeCinqMegaoctetsEstRefuse() {
		long id = creer(parent, "{}");
		var reponse = parent.envoyerFichier("/api/declarations/" + id + "/pieces?type=AUTRE", "gros.pdf",
				new byte[8 * 1024 * 1024]);
		assertThat(reponse.statusCode()).isEqualTo(413);
	}

	@Test
	void lesPiecesEtLesBrouillonsSontLimites() {
		long id = creer(parent, "{}");
		for (int i = 0; i < 10; i++) {
			joindre(parent, id, "AUTRE", "a.pdf", PDF);
		}
		assertThat(parent.envoyerFichier("/api/declarations/" + id + "/pieces?type=AUTRE", "a.pdf", PDF).body())
			.contains("TROP_DE_PIECES");
		for (int i = 0; i < 9; i++) {
			creer(parent, "{}");
		}
		assertThat(parent.post("/api/declarations", "{}").body()).contains("TROP_DE_BROUILLONS");
	}

	@Test
	void uneMauvaiseRequeteNeProvoquePasDErreurServeur() {
		long id = creer(parent, "{}");
		assertThat(List.of(parent.get("/api/declarations?statut=RIEN").statusCode(),
				parent.post("/api/declarations", "{\"enfant\":{\"sexe\":\"X\"}}").statusCode(),
				parent.post("/api/declarations", "{\"mere\":{\"nom\":\"" + "a".repeat(101) + "\"}}").statusCode(),
				parent.post("/api/declarations/" + id + "/actions", "{}").statusCode(),
				parent.get("/api/declarations/0").statusCode()))
			.containsExactly(400, 400, 400, 400, 404);
	}

	private long soumise() {
		long id = creer(parent, complet(aujourdhui()));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
		return id;
	}

	private static LocalDate aujourdhui() {
		return LocalDate.now(ZoneId.of("Africa/Douala"));
	}

	private static String identite(String nom, String naissance) {
		return """
				{"nom":"%s","prenoms":"Test","dateNaissance":"%s","lieuNaissance":"Ndoumba","nationalite":"Camerounaise",
				"profession":"Commerçante","domicile":"Ndoumba","numeroPieceIdentite":"FICTIF-1"}""".formatted(nom, naissance);
	}

	private static String complet(LocalDate naissance) {
		return """
				{"declarant":{"nom":"Mbarga","qualite":"MERE","telephone":"600000000"},
				"enfant":{"nom":"Mbarga","prenoms":"Awa","sexe":"F","dateNaissance":"%s","heureNaissance":"06:30",
				"lieuNaissance":"Ndoumba"},"pereDeclare":false,"mere":%s}""".formatted(naissance, MERE);
	}

	private static long creer(Navigateur n, String contenu) {
		var reponse = n.post("/api/declarations", contenu);
		assertThat(reponse.statusCode()).as(reponse.body()).isEqualTo(201);
		return id(reponse);
	}

	private static long id(HttpResponse<String> reponse) {
		return JsonPath.<Number>read(reponse.body(), "$.id").longValue();
	}

	private static long version(Navigateur n, long id) {
		return JsonPath.<Number>read(n.get("/api/declarations/" + id).body(), "$.version").longValue();
	}

	private static List<Integer> idsListes(Navigateur n) {
		return JsonPath.read(n.get("/api/declarations").body(), "$.declarations[*].id");
	}

	private static HttpResponse<String> modifier(Navigateur n, long id, String contenu) {
		return modifier(n, id, contenu, version(n, id));
	}

	private static HttpResponse<String> modifier(Navigateur n, long id, String contenu, long version) {
		return n.put("/api/declarations/" + id, "{\"version\":%d,\"contenu\":%s}".formatted(version, contenu));
	}

	private static HttpResponse<String> agir(Navigateur n, long id, String action, String motif) {
		return agir(n, id, action, motif, version(n, id));
	}

	private static HttpResponse<String> agir(Navigateur n, long id, String action, String motif, long version) {
		return n.post("/api/declarations/" + id + "/actions", "{\"action\":\"%s\",\"version\":%d,\"commentaire\":%s}"
			.formatted(action, version, motif == null ? "null" : "\"" + motif + "\""));
	}

	private static long joindre(Navigateur n, long id, String type, String nom, byte[] contenu) {
		var reponse = n.envoyerFichier("/api/declarations/" + id + "/pieces?type=" + type, nom, contenu);
		assertThat(reponse.statusCode()).as(reponse.body()).isEqualTo(201);
		return id(reponse);
	}

	private static void joindrePieces(Navigateur n, long id) {
		joindre(n, id, "CERTIFICAT_NAISSANCE", "certificat.pdf", PDF);
		joindre(n, id, "PIECE_IDENTITE_MERE", "mere.pdf", PDF);
	}

	private Navigateur connecte(String role) {
		String email = "declaration" + numero.incrementAndGet() + "@exemple.test";
		jdbc.update("""
				INSERT INTO utilisateur (nom, prenoms, email, mot_de_passe_hash, role)
				VALUES ('Test', 'Test', ?, ?, ?)""", email, encodeur.encode("un-mot-de-passe-long"), role);
		var n = new Navigateur(port);
		assertThat(n.connecter(email, "un-mot-de-passe-long")).isEqualTo(204);
		return n;
	}

}
