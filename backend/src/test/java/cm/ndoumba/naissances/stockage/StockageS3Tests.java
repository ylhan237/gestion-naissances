package cm.ndoumba.naissances.stockage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.Random;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

/** Contre un vrai serveur S3, le même que dans le cluster. */
@Testcontainers
class StockageS3Tests {

	private static final String CLE = "cle-de-test";

	private static final String SECRET = "secret-de-test";

	@Container
	static final GenericContainer<?> SERVEUR = new GenericContainer<>("chrislusf/seaweedfs:4.59")
		.withEnv("AWS_ACCESS_KEY_ID", CLE)
		.withEnv("AWS_SECRET_ACCESS_KEY", SECRET)
		.withCommand("server", "-s3", "-dir=/data", "-ip.bind=0.0.0.0", "-master.volumeSizeLimitMB=64")
		.withExposedPorts(8333)
		// 403 : le serveur est prêt et refuse les visiteurs sans clé
		.waitingFor(Wait.forHttp("/").forPort(8333).forStatusCode(403));

	private static StockageS3 stockage;

	@BeforeAll
	static void preparer() {
		System.setProperty("aws.accessKeyId", CLE);
		System.setProperty("aws.secretAccessKey", SECRET);
		try (var s3 = S3Client.builder().region(Region.EU_WEST_3).endpointOverride(URI.create(adresse())).forcePathStyle(true).build()) {
			s3.createBucket(r -> r.bucket("pieces"));
		}
		stockage = new StockageS3("pieces", "eu-west-3", adresse());
	}

	@AfterAll
	static void nettoyer() {
		System.clearProperty("aws.accessKeyId");
		System.clearProperty("aws.secretAccessKey");
		stockage.fermer();
	}

	@Test
	void unFichierRevientALIdentiquePuisDisparait() {
		var contenu = new byte[5 * 1024 * 1024];
		new Random(1).nextBytes(contenu);
		stockage.enregistrer("declarations/1/a", contenu);
		assertThat(stockage.lire("declarations/1/a")).isEqualTo(contenu);
		stockage.supprimer("declarations/1/a");
		assertThatThrownBy(() -> stockage.lire("declarations/1/a")).isInstanceOf(NoSuchKeyException.class);
	}

	@Test
	void unFichierExistantNEstJamaisEcrase() {
		stockage.enregistrer("actes/2026/1", "original".getBytes());
		assertThatThrownBy(() -> stockage.enregistrer("actes/2026/1", "autre".getBytes()))
			.isInstanceOfSatisfying(S3Exception.class, e -> assertThat(e.statusCode()).isEqualTo(412));
		assertThat(stockage.lire("actes/2026/1")).isEqualTo("original".getBytes());
	}

	/** L'annulation d'une transaction peut supprimer un fichier qui n'a jamais été écrit. */
	@Test
	void supprimerUnFichierAbsentNeFaitRien() {
		stockage.supprimer("declarations/9/absent");
	}

	@Test
	void unServeurInjoignableEchoueVite() {
		var coupe = new StockageS3("pieces", "eu-west-3", "http://127.0.0.1:1");
		long debut = System.nanoTime();
		assertThatThrownBy(() -> coupe.enregistrer("x", new byte[1])).isInstanceOf(SdkException.class);
		assertThat(System.nanoTime() - debut).isLessThan(16_000_000_000L);
		coupe.fermer();
	}

	private static String adresse() {
		return "http://" + SERVEUR.getHost() + ":" + SERVEUR.getMappedPort(8333);
	}

}
