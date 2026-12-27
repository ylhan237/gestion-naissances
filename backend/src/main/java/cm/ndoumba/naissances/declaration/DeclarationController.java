package cm.ndoumba.naissances.declaration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.declaration.DeclarationVue.PageDeclarations;
import cm.ndoumba.naissances.declaration.DeclarationVue.PieceVue;

@RestController
@RequestMapping("/api/declarations")
class DeclarationController {

	/** « version » : celle affichée à l'écran. Si le dossier a changé depuis, la demande est refusée. */
	record Modification(@NotNull Long version, @NotNull @Valid Contenu contenu) {
	}

	record DemandeAction(@NotNull Action action, @NotNull Long version, @Size(max = 1000) String commentaire) {
	}

	private final DeclarationService declarations;

	private final PieceService pieces;

	DeclarationController(DeclarationService declarations, PieceService pieces) {
		this.declarations = declarations;
		this.pieces = pieces;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	DeclarationVue creer(@Valid @RequestBody Contenu contenu, @AuthenticationPrincipal CompteConnecte compte) {
		return declarations.creer(contenu, compte);
	}

	@GetMapping
	PageDeclarations lister(@RequestParam(required = false) Statut statut,
			@RequestParam(defaultValue = "") @Size(max = 100) String recherche, @RequestParam(defaultValue = "0") @Min(0) int page, @AuthenticationPrincipal CompteConnecte compte) {
		return declarations.lister(statut, recherche, page, compte);
	}

	@GetMapping("/{id}")
	DeclarationVue lire(@PathVariable long id, @AuthenticationPrincipal CompteConnecte compte) {
		return declarations.lire(id, compte);
	}

	@PutMapping("/{id}")
	DeclarationVue modifier(@PathVariable long id, @Valid @RequestBody Modification m,
			@AuthenticationPrincipal CompteConnecte compte) {
		return declarations.modifier(id, m.version(), m.contenu(), compte);
	}

	@PostMapping("/{id}/actions")
	DeclarationVue agir(@PathVariable long id, @Valid @RequestBody DemandeAction a,
			@AuthenticationPrincipal CompteConnecte compte) {
		return declarations.agir(id, a.action(), a.version(), a.commentaire(), compte);
	}

	@PostMapping("/{id}/pieces")
	@ResponseStatus(HttpStatus.CREATED)
	PieceVue ajouterPiece(@PathVariable long id, @RequestParam PieceJointe.Type type,
			@RequestParam MultipartFile fichier, @AuthenticationPrincipal CompteConnecte compte) throws IOException {
		return pieces.ajouter(id, type, fichier.getOriginalFilename(), fichier.getBytes(), compte);
	}

	@GetMapping("/{id}/pieces/{pieceId}")
	ResponseEntity<byte[]> telecharger(@PathVariable long id, @PathVariable long pieceId,
			@AuthenticationPrincipal CompteConnecte compte) {
		var fichier = pieces.telecharger(id, pieceId, compte);
		// « attachment » : le navigateur télécharge, il n'exécute jamais un fichier reçu
		var disposition = ContentDisposition.attachment().filename(fichier.nom(), StandardCharsets.UTF_8).build();
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
			.contentType(MediaType.parseMediaType(fichier.typeMime()))
			.body(fichier.contenu());
	}

	@DeleteMapping("/{id}/pieces/{pieceId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void supprimerPiece(@PathVariable long id, @PathVariable long pieceId,
			@AuthenticationPrincipal CompteConnecte compte) {
		pieces.supprimer(id, pieceId, compte);
	}

}
