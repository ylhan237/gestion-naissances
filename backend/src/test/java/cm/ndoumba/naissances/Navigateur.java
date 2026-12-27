package cm.ndoumba.naissances;

import java.io.ByteArrayOutputStream;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** Se comporte comme le site dans un navigateur : garde les cookies et renvoie le jeton CSRF. */
class Navigateur {

	private final CookieManager cookies = new CookieManager();

	private final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

	private final String racine;

	Navigateur(int port) {
		this.racine = "http://localhost:" + port;
		get("/api/auth/moi");
	}

	HttpResponse<String> get(String chemin) {
		return envoyer(HttpRequest.newBuilder(URI.create(racine + chemin)));
	}

	byte[] telecharger(String chemin) {
		try {
			return client.send(HttpRequest.newBuilder(URI.create(racine + chemin)).build(), BodyHandlers.ofByteArray()).body();
		}
		catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	HttpResponse<String> post(String chemin, String json) {
		return envoyer(avecJeton(chemin).header("Content-Type", "application/json").POST(BodyPublishers.ofString(json)));
	}

	HttpResponse<String> put(String chemin, String json) {
		return envoyer(avecJeton(chemin).header("Content-Type", "application/json").PUT(BodyPublishers.ofString(json)));
	}

	HttpResponse<String> supprimer(String chemin) {
		return envoyer(avecJeton(chemin).DELETE());
	}

	HttpResponse<String> envoyerFichier(String chemin, String nom, byte[] contenu) {
		var corps = new ByteArrayOutputStream();
		corps.writeBytes(("--limite\r\nContent-Disposition: form-data; name=\"fichier\"; filename=\"" + nom
				+ "\"\r\nContent-Type: application/pdf\r\n\r\n").getBytes(StandardCharsets.UTF_8));
		corps.writeBytes(contenu);
		corps.writeBytes("\r\n--limite--\r\n".getBytes(StandardCharsets.UTF_8));
		return envoyer(avecJeton(chemin).header("Content-Type", "multipart/form-data; boundary=limite")
			.POST(BodyPublishers.ofByteArray(corps.toByteArray())));
	}

	HttpResponse<String> postSansJeton(String chemin) {
		return envoyer(HttpRequest.newBuilder(URI.create(racine + chemin)).POST(BodyPublishers.noBody()));
	}

	int connecter(String email, String motDePasse) {
		String formulaire = "email=" + URLEncoder.encode(email, StandardCharsets.UTF_8) + "&motDePasse="
				+ URLEncoder.encode(motDePasse, StandardCharsets.UTF_8);
		return envoyer(avecJeton("/api/auth/connexion").header("Content-Type", "application/x-www-form-urlencoded")
			.POST(BodyPublishers.ofString(formulaire))).statusCode();
	}

	Optional<HttpCookie> cookie(String nom) {
		return cookies.getCookieStore().getCookies().stream().filter(c -> c.getName().equals(nom)).findFirst();
	}

	private HttpRequest.Builder avecJeton(String chemin) {
		return HttpRequest.newBuilder(URI.create(racine + chemin))
			.header("X-XSRF-TOKEN", cookie("XSRF-TOKEN").orElseThrow().getValue());
	}

	private HttpResponse<String> envoyer(HttpRequest.Builder requete) {
		try {
			return client.send(requete.build(), BodyHandlers.ofString());
		}
		catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

}
