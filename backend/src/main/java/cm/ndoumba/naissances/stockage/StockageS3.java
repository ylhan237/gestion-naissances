package cm.ndoumba.naissances.stockage;

import java.net.URI;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/** Partagé entre toutes les copies de l'API. Les clés d'accès viennent de l'environnement, jamais du code. */
@Component
@ConditionalOnProperty(name = "app.stockage.type", havingValue = "s3")
class StockageS3 implements Stockage {

	private final S3Client s3;

	private final String bucket;

	/** Adresse vide : le vrai S3 d'AWS. Sinon, un serveur compatible. */
	StockageS3(@Value("${app.stockage.s3.bucket}") String bucket, @Value("${app.stockage.s3.region}") String region,
			@Value("${app.stockage.s3.adresse}") String adresse) {
		this.bucket = bucket;
		var client = S3Client.builder()
			.region(Region.of(region))
			.httpClientBuilder(UrlConnectionHttpClient.builder())
			// Un dossier reste réservé dans la base pendant l'envoi : mieux vaut échouer que bloquer
			.overrideConfiguration(c -> c.apiCallTimeout(Duration.ofSeconds(15)));
		if (!adresse.isBlank()) {
			client.endpointOverride(URI.create(adresse)).forcePathStyle(true);
		}
		this.s3 = client.build();
	}

	@Override
	public void enregistrer(String cle, byte[] contenu) {
		// ifNoneMatch : comme sur disque, refuse d'écraser un fichier existant
		s3.putObject(r -> r.bucket(bucket).key(cle).ifNoneMatch("*"), RequestBody.fromBytes(contenu));
	}

	@Override
	public byte[] lire(String cle) {
		return s3.getObjectAsBytes(r -> r.bucket(bucket).key(cle)).asByteArray();
	}

	@Override
	public void supprimer(String cle) {
		s3.deleteObject(r -> r.bucket(bucket).key(cle));
	}

	@PreDestroy
	void fermer() {
		s3.close();
	}

}
