package cm.ndoumba.naissances.acte;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ActeController {

	private static final int PAR_PAGE = 20;

	record PageActes(List<ActeRepository.Ligne> actes, int page, long total) {
	}

	/** Public : le strict minimum, sans aucun nom. */
	record Verification(boolean authentique, String numero, LocalDate etabliLe) {
	}

	private final ActeService service;

	private final ActeRepository actes;

	ActeController(ActeService service, ActeRepository actes) {
		this.service = service;
		this.actes = actes;
	}

	/** Recherche dans le registre par numéro exact ou par nom de l'enfant. */
	@GetMapping("/api/actes")
	PageActes chercher(@RequestParam(defaultValue = "") @Size(max = 100) String recherche,
			@RequestParam(defaultValue = "0") @Min(0) int page) {
		String texte = recherche.strip();
		return new PageActes(actes.chercher(texte, PAR_PAGE, (long) page * PAR_PAGE), page, actes.compter(texte));
	}

	@GetMapping("/api/actes/{id}/pdf")
	ResponseEntity<byte[]> telecharger(@PathVariable long id) {
		var acte = service.telecharger(id);
		String nom = "acte-" + acte.numero().replace('/', '-') + ".pdf";
		return ResponseEntity.ok()
			.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nom).build().toString())
			.contentType(MediaType.APPLICATION_PDF)
			.body(acte.contenu());
	}

	@GetMapping("/api/verification/{code}")
	Verification verifier(@PathVariable @Size(max = 40) String code) {
		return service.verifier(code)
			.map(a -> new Verification(true, a.numero(), a.etabliLe()))
			.orElse(new Verification(false, null, null));
	}

}
