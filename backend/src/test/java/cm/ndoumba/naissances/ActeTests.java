package cm.ndoumba.naissances;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.jayway.jsonpath.JsonPath;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

/** Validation par l'officier : l'acte, son numéro, son PDF et sa vérification publique. */
@IntegrationTest
class ActeTests extends ParcoursTest {

	@Test
	void validerCreeUnActeConformeEtVerifiable() throws Exception {
		String contenu = complet(aujourdhui()).replace("Awa", "Awa Ŋgɔ́nɛ")
			.replace("\"pereDeclare\":false", "\"pereDeclare\":true,\"pere\":" + PERE);
		long id = transmise(contenu);
		String vue = valider(id);
		String numero = JsonPath.read(vue, "$.acte.numero");
		assertThat(JsonPath.<String>read(vue, "$.statut")).isEqualTo("VALIDEE");
		assertThat(numero).matches(aujourdhui().getYear() + "/\\d{4}");

		byte[] pdf = officier.telecharger(cheminPdf(vue));
		Files.write(Path.of("target/acte-exemple.pdf"), pdf);
		try (var document = Loader.loadPDF(pdf)) {
			assertThat(document.getNumberOfPages()).isEqualTo(1);
			String texte = new PDFTextStripper().getText(document);
			assertThat(texte).contains("ACTE DE NAISSANCE", numero, "MBARGA", "Awa Ŋgɔ", "ESSOMBA", "Née le",
					"à 06 h 30", "douze avril mille neuf cent quatre-vingt-dix-huit", "MBARGA, mère", "Secretary",
					"SPÉCIMEN, projet de démonstration");

			String adresse = lireQrCode(document);
			assertThat(adresse).startsWith("http://localhost:5173/verification/");
			String code = adresse.substring(adresse.lastIndexOf('/') + 1);
			String imprime = String.join("-", code.split("(?<=\\G.{4})"));
			assertThat(texte).contains(imprime);

			String verification = new Navigateur(port).get("/api/verification/" + imprime.toLowerCase()).body();
			assertThat(verification).contains("\"authentique\":true", numero).doesNotContainIgnoringCase("mbarga");
		}
		assertThat(new Navigateur(port).get("/api/verification/ABCD-EFGH-JKLM-NPQR").body())
			.contains("\"authentique\":false");
	}

	@Test
	void unPereNonDeclareLaisseLesRubriquesVides() throws Exception {
		String vue = valider(transmise(complet(aujourdhui())));
		try (var document = Loader.loadPDF(officier.telecharger(cheminPdf(vue)))) {
			assertThat(new PDFTextStripper().getText(document)).doesNotContainIgnoringCase("inconnu")
				.contains("De / Of");
		}
	}

	@Test
	void desTextesTresLongsTiennentSurUnePage() throws Exception {
		String mot = "Wwwwwwwwwwwwwwwwwwww ".repeat(10).substring(0, 199);
		String contenu = complet(aujourdhui()).replace("\"domicile\":\"Ndoumba\"", "\"domicile\":\"" + mot + "\"")
			.replace("\"lieuNaissance\":\"Ndoumba\"", "\"lieuNaissance\":\"" + "W".repeat(150) + "\"")
			.replace("\"prenoms\":\"Test\"", "\"prenoms\":\"" + mot.substring(0, 149) + "\"")
			.replace("Commerçante", mot.substring(0, 119));
		String vue = valider(transmise(contenu));
		byte[] pdf = officier.telecharger(cheminPdf(vue));
		Files.write(Path.of("target/acte-long.pdf"), pdf);
		try (var document = Loader.loadPDF(pdf)) {
			assertThat(lireQrCode(document)).contains("/verification/");
			assertThat(new PDFTextStripper().getText(document)).contains("MBARGA, mère");
		}
	}

	@Test
	void unCaractereImpossibleAImprimerEstRefuseALEnvoi() {
		long id = creer(parent, complet(aujourdhui()).replace("Awa", "Awa 😀"));
		joindrePieces(parent, id);
		assertThat(agir(parent, id, "SOUMETTRE", null).body()).contains("enfant.prenoms", "impossible à imprimer");
	}

	@Test
	void desValidationsSimultaneesDonnentDesNumerosQuiSeSuivent() {
		var dossiers = IntStream.range(0, 5).mapToLong(i -> transmise(complet(aujourdhui()))).boxed().toList();
		int avant = dernierNumero();
		var officiers = Stream.generate(() -> connecte("OFFICIER")).limit(5).toList();
		var essais = IntStream.range(0, 5)
			.mapToObj(i -> CompletableFuture
				.supplyAsync(() -> agir(officiers.get(i), dossiers.get(i), "VALIDER", null).body()))
			.toList();
		var numeros = essais.stream()
			.map(CompletableFuture::join)
			.map(v -> Integer.parseInt(JsonPath.<String>read(v, "$.acte.numero").split("/")[1]))
			.toList();
		assertThat(numeros).containsExactlyInAnyOrder(avant + 1, avant + 2, avant + 3, avant + 4, avant + 5);
	}

	@Test
	void uneDoubleValidationNeCreeQuUnActe() {
		long id = transmise(complet(aujourdhui()));
		long version = version(officier, id);
		var collegue = connecte("OFFICIER");
		var codes = Stream.of(officier, collegue)
			.map(n -> CompletableFuture.supplyAsync(() -> agir(n, id, "VALIDER", null, version).statusCode()))
			.toList();
		assertThat(codes.stream().map(CompletableFuture::join)).containsExactlyInAnyOrder(200, 409);
	}

	/** Si le disque est en panne, rien n'est gardé : ni statut, ni numéro. */
	@Test
	void unEchecDuStockageAnnuleTout() throws Exception {
		valider(transmise(complet(aujourdhui())));
		long id = transmise(complet(aujourdhui()));
		int avant = dernierNumero();
		var dossier = Path.of("target/pieces-test/actes/" + aujourdhui().getYear());
		var cote = dossier.resolveSibling("mis-de-cote");
		Files.move(dossier, cote);
		Files.writeString(dossier, "un fichier à la place du dossier");
		try {
			assertThat(agir(officier, id, "VALIDER", null).statusCode()).isEqualTo(500);
		}
		finally {
			Files.delete(dossier);
			Files.move(cote, dossier);
		}
		assertThat(dernierNumero()).isEqualTo(avant);
		assertThat(officier.get("/api/declarations/" + id).body()).contains("\"statut\":\"TRANSMISE\"");
		assertThat(valider(id)).contains("/%04d\"".formatted(avant + 1));
	}

	@Test
	void unAgentDevenuOfficierNeValidePasSonPropreDossier() {
		long id = transmise(complet(aujourdhui()));
		jdbc.update("""
				UPDATE utilisateur SET role = 'OFFICIER' WHERE id =
				(SELECT utilisateur_id FROM historique WHERE declaration_id = ? AND nouveau_statut = 'TRANSMISE')""", id);
		String email = jdbc.queryForObject("""
				SELECT u.email FROM utilisateur u JOIN historique h ON h.utilisateur_id = u.id
				WHERE h.declaration_id = ? AND h.nouveau_statut = 'TRANSMISE'""", String.class, id);
		var promu = new Navigateur(port);
		promu.connecter(email, "un-mot-de-passe-long");
		assertThat(agir(promu, id, "VALIDER", null).body()).contains("MEME_SIGNATAIRE");
	}

	@Test
	void leRegistreEstReserveALaMairie() {
		String vue = valider(transmise(complet(aujourdhui())));
		String numero = JsonPath.read(vue, "$.acte.numero");
		long declaration = JsonPath.<Number>read(vue, "$.id").longValue();
		assertThat(parent.get("/api/declarations/" + declaration).body()).contains(numero);
		for (var refuse : List.of(parent, connecte("ADMIN"))) {
			assertThat(refuse.get(cheminPdf(vue)).statusCode()).isEqualTo(403);
			assertThat(refuse.get("/api/actes").statusCode()).isEqualTo(403);
		}
		assertThat(new Navigateur(port).get(cheminPdf(vue)).statusCode()).isEqualTo(401);
		assertThat(agir(agent, declaration, "VALIDER", null).statusCode()).isEqualTo(403);
	}

	@Test
	void onRetrouveUnActeParNumeroOuParNom() {
		String vue = valider(transmise(complet(aujourdhui()).replace("Awa", "Zénobie")));
		String numero = JsonPath.read(vue, "$.acte.numero");
		assertThat(agent.get("/api/actes?recherche=" + numero).body()).contains("\"total\":1", "Zénobie");
		assertThat(agent.get("/api/actes?recherche=mbarga%20z%C3%A9no").body()).contains("\"total\":1", numero);
		assertThat(agent.get("/api/actes?recherche=%25").body()).contains("\"total\":0");
		assertThat(agent.get("/api/actes/0/pdf").statusCode()).isEqualTo(404);
	}

	private String valider(long id) {
		var reponse = agir(officier, id, "VALIDER", null);
		assertThat(reponse.statusCode()).as(reponse.body()).isEqualTo(200);
		return reponse.body();
	}

	private static String cheminPdf(String vue) {
		return "/api/actes/" + JsonPath.<Number>read(vue, "$.acte.id") + "/pdf";
	}

	private int dernierNumero() {
		return jdbc.queryForList("SELECT dernier_numero FROM compteur_acte WHERE annee = ?", Integer.class,
				aujourdhui().getYear()).stream().findFirst().orElse(0);
	}

	/** Lit l'image de la page, comme l'appareil photo d'un téléphone. */
	private static String lireQrCode(PDDocument document) throws Exception {
		var image = new PDFRenderer(document).renderImageWithDPI(0, 200);
		int largeur = image.getWidth();
		int hauteur = image.getHeight();
		var pixels = image.getRGB(0, 0, largeur, hauteur, null, 0, largeur);
		var source = new RGBLuminanceSource(largeur, hauteur, pixels);
		return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source))).getText();
	}

}
