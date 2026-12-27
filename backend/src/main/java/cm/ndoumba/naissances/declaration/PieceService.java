package cm.ndoumba.naissances.declaration;

import java.util.Arrays;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cm.ndoumba.naissances.commun.RegleException;
import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.declaration.DeclarationVue.PieceVue;
import cm.ndoumba.naissances.stockage.Fichiers;

@Service
@Transactional
class PieceService {

	private static final int PIECES_MAX = 10;

	private final DeclarationService declarations;

	private final DeclarationRepository depot;

	private final PieceJointeRepository pieces;

	private final Fichiers fichiers;

	PieceService(DeclarationService declarations, DeclarationRepository depot, PieceJointeRepository pieces,
			Fichiers fichiers) {
		this.declarations = declarations;
		this.depot = depot;
		this.pieces = pieces;
		this.fichiers = fichiers;
	}

	record Fichier(String nom, String typeMime, byte[] contenu) {
	}

	PieceVue ajouter(long declarationId, PieceJointe.Type type, String nom, byte[] contenu, CompteConnecte compte) {
		declarations.reserverPourModifier(declarationId, compte);
		if (pieces.findByDeclarationIdOrderById(declarationId).size() >= PIECES_MAX) {
			throw new RegleException(HttpStatus.CONFLICT, "TROP_DE_PIECES", PIECES_MAX + " pièces au maximum");
		}
		String mime = reconnaitre(contenu);
		String cle = "declarations/" + declarationId + "/" + UUID.randomUUID();
		String sha256 = fichiers.enregistrer(cle, contenu);
		return PieceVue.de(pieces.saveAndFlush(new PieceJointe(declarationId, type, nettoyerNom(nom), mime,
				contenu.length, sha256, cle)));
	}

	@Transactional(readOnly = true)
	Fichier telecharger(long declarationId, long pieceId, CompteConnecte compte) {
		declarations.visible(depot.findById(declarationId).orElse(null), compte);
		var piece = trouver(declarationId, pieceId);
		byte[] contenu = fichiers.lire(piece.getCleStockage(), piece.getSha256());
		return new Fichier(piece.getNomFichier(), piece.getTypeMime(), contenu);
	}

	void supprimer(long declarationId, long pieceId, CompteConnecte compte) {
		declarations.reserverPourModifier(declarationId, compte);
		var piece = trouver(declarationId, pieceId);
		pieces.delete(piece);
		fichiers.supprimer(piece.getCleStockage());
	}

	private PieceJointe trouver(long declarationId, long pieceId) {
		return pieces.findByIdAndDeclarationId(pieceId, declarationId)
			.orElseThrow(() -> new RegleException(HttpStatus.NOT_FOUND, "PIECE_INTROUVABLE", "Pièce introuvable"));
	}

	// On lit les premiers octets : l'extension et le type annoncés par le navigateur se falsifient
	private static String reconnaitre(byte[] contenu) {
		if (commencePar(contenu, "%PDF-".getBytes())) {
			return "application/pdf";
		}
		if (commencePar(contenu, new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF })) {
			return "image/jpeg";
		}
		if (commencePar(contenu, new byte[] { (byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n' })) {
			return "image/png";
		}
		throw new RegleException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "FORMAT_REFUSE", "Formats acceptés : PDF, JPEG, PNG");
	}

	private static boolean commencePar(byte[] contenu, byte[] debut) {
		return contenu.length >= debut.length && Arrays.equals(contenu, 0, debut.length, debut, 0, debut.length);
	}

	private static String nettoyerNom(String nom) {
		String propre = nom == null ? "" : nom.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "").strip();
		if (propre.isEmpty()) {
			return "document";
		}
		return propre.length() > 255 ? propre.substring(propre.length() - 255) : propre;
	}

}
