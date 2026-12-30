package cm.ndoumba.naissances.stockage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Pour le développement et Docker Compose : une seule copie de l'API peut y accéder. */
@Component
@ConditionalOnProperty(name = "app.stockage.type", havingValue = "disque")
class StockageDisque implements Stockage {

	private final Path racine;

	StockageDisque(@Value("${app.stockage.dossier}") Path dossier) {
		this.racine = dossier.toAbsolutePath().normalize();
	}

	@Override
	public void enregistrer(String cle, byte[] contenu) {
		try {
			var fichier = chemin(cle);
			Files.createDirectories(fichier.getParent());
			Files.write(fichier, contenu, StandardOpenOption.CREATE_NEW);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public byte[] lire(String cle) {
		try {
			return Files.readAllBytes(chemin(cle));
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public void supprimer(String cle) {
		try {
			Files.deleteIfExists(chemin(cle));
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private Path chemin(String cle) {
		var fichier = racine.resolve(cle).normalize();
		if (!fichier.startsWith(racine)) {
			throw new IllegalArgumentException("Clé hors du dossier de stockage");
		}
		return fichier;
	}

}
