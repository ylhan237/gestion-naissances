package cm.ndoumba.naissances;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Un parent, un agent et un officier connectés, et les gestes courants sur une déclaration. */
abstract class ParcoursTest {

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

	long soumise() {
		long id = creer(parent, complet(aujourdhui()));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
		return id;
	}

	long transmise(String contenu) {
		long id = creer(parent, contenu);
		joindrePieces(parent, id);
		if (contenu.contains("\"pereDeclare\":true")) {
			joindre(parent, id, "PIECE_IDENTITE_PERE", "pere.pdf", PDF);
		}
		assertThat(agir(parent, id, "SOUMETTRE", null).statusCode()).isEqualTo(200);
		agir(agent, id, "PRENDRE_EN_CHARGE", null);
		assertThat(agir(agent, id, "TRANSMETTRE", null).statusCode()).isEqualTo(200);
		return id;
	}

	static LocalDate aujourdhui() {
		return LocalDate.now(ZoneId.of("Africa/Douala"));
	}

	static String identite(String nom, String naissance) {
		return """
				{"nom":"%s","prenoms":"Test","dateNaissance":"%s","lieuNaissance":"Ndoumba","nationalite":"Camerounaise",
				"profession":"Commerçante","domicile":"Ndoumba","numeroPieceIdentite":"FICTIF-1"}""".formatted(nom, naissance);
	}

	static String complet(LocalDate naissance) {
		return """
				{"declarant":{"nom":"Mbarga","qualite":"MERE","telephone":"600000000"},
				"enfant":{"nom":"Mbarga","prenoms":"Awa","sexe":"F","dateNaissance":"%s","heureNaissance":"06:30",
				"lieuNaissance":"Ndoumba"},"pereDeclare":false,"mere":%s}""".formatted(naissance, MERE);
	}

	static long creer(Navigateur n, String contenu) {
		var reponse = n.post("/api/declarations", contenu);
		assertThat(reponse.statusCode()).as(reponse.body()).isEqualTo(201);
		return id(reponse);
	}

	static long id(HttpResponse<String> reponse) {
		return JsonPath.<Number>read(reponse.body(), "$.id").longValue();
	}

	static long version(Navigateur n, long id) {
		return JsonPath.<Number>read(n.get("/api/declarations/" + id).body(), "$.version").longValue();
	}

	static List<Integer> idsListes(Navigateur n) {
		return JsonPath.read(n.get("/api/declarations").body(), "$.declarations[*].id");
	}

	static HttpResponse<String> modifier(Navigateur n, long id, String contenu) {
		return modifier(n, id, contenu, version(n, id));
	}

	static HttpResponse<String> modifier(Navigateur n, long id, String contenu, long version) {
		return n.put("/api/declarations/" + id, "{\"version\":%d,\"contenu\":%s}".formatted(version, contenu));
	}

	static HttpResponse<String> agir(Navigateur n, long id, String action, String motif) {
		return agir(n, id, action, motif, version(n, id));
	}

	static HttpResponse<String> agir(Navigateur n, long id, String action, String motif, long version) {
		return n.post("/api/declarations/" + id + "/actions", "{\"action\":\"%s\",\"version\":%d,\"commentaire\":%s}"
			.formatted(action, version, motif == null ? "null" : "\"" + motif + "\""));
	}

	static long joindre(Navigateur n, long id, String type, String nom, byte[] contenu) {
		var reponse = n.envoyerFichier("/api/declarations/" + id + "/pieces?type=" + type, nom, contenu);
		assertThat(reponse.statusCode()).as(reponse.body()).isEqualTo(201);
		return id(reponse);
	}

	static void joindrePieces(Navigateur n, long id) {
		joindre(n, id, "CERTIFICAT_NAISSANCE", "certificat.pdf", PDF);
		joindre(n, id, "PIECE_IDENTITE_MERE", "mere.pdf", PDF);
	}

	Navigateur connecte(String role) {
		String email = "declaration" + numero.incrementAndGet() + "@exemple.test";
		jdbc.update("""
				INSERT INTO utilisateur (nom, prenoms, email, mot_de_passe_hash, role)
				VALUES ('Test', 'Test', ?, ?, ?)""", email, encodeur.encode("un-mot-de-passe-long"), role);
		var n = new Navigateur(port);
		assertThat(n.connecter(email, "un-mot-de-passe-long")).isEqualTo(204);
		return n;
	}

}
