package cm.ndoumba.naissances.stockage;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Garde les fichiers et la base d'accord : à utiliser dans une transaction. */
@Component
public class Fichiers {

	private final Stockage stockage;

	Fichiers(Stockage stockage) {
		this.stockage = stockage;
	}

	/** Renvoie l'empreinte SHA-256. Si la transaction échoue ensuite, le fichier est retiré. */
	public String enregistrer(String cle, byte[] contenu) {
		apresTransaction(TransactionSynchronization.STATUS_ROLLED_BACK, () -> stockage.supprimer(cle));
		stockage.enregistrer(cle, contenu);
		return sha256(contenu);
	}

	public byte[] lire(String cle, String sha256) {
		byte[] contenu = stockage.lire(cle);
		if (!sha256(contenu).equals(sha256)) {
			throw new IllegalStateException("Fichier altéré dans le stockage : " + cle);
		}
		return contenu;
	}

	/** Le fichier part seulement quand la base a confirmé. */
	public void supprimer(String cle) {
		apresTransaction(TransactionSynchronization.STATUS_COMMITTED, () -> stockage.supprimer(cle));
	}

	private static String sha256(byte[] contenu) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu));
		}
		catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void apresTransaction(int resultat, Runnable tache) {
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
			@Override
			public void afterCompletion(int statut) {
				if (statut == resultat) {
					tache.run();
				}
			}
		});
	}

}
