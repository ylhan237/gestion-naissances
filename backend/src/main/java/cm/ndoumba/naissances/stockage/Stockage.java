package cm.ndoumba.naissances.stockage;

/** Où sont rangés les fichiers. Le reste du code ignore si c'est un disque ou S3. */
public interface Stockage {

	void enregistrer(String cle, byte[] contenu);

	byte[] lire(String cle);

	void supprimer(String cle);

}
