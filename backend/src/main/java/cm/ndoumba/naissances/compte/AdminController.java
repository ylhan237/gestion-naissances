package cm.ndoumba.naissances.compte;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestion des comptes, réservée au rôle ADMIN par SecuriteConfiguration. */
@RestController
@RequestMapping("/api/admin/utilisateurs")
class AdminController {

	record NouveauCompte(@NotBlank @Size(max = 100) String nom, @NotBlank @Size(max = 150) String prenoms,
			@NotBlank @Email @Size(max = 254) String email,
			@Pattern(regexp = "\\+?[0-9]{8,15}") String telephone, @NotNull Role role, Langue langue) {
	}

	record Acces(@NotNull Role role, @NotNull Boolean actif) {
	}

	/** Le mot de passe provisoire n'est montré qu'une fois. */
	record CompteCree(CompteVue compte, String motDePasseProvisoire) {
	}

	record MotDePasseProvisoire(String motDePasseProvisoire) {
	}

	record PageComptes(List<CompteVue> comptes, int page, int pages, long total) {
	}

	private final CompteService comptes;

	AdminController(CompteService comptes) {
		this.comptes = comptes;
	}

	@GetMapping
	PageComptes lister(@RequestParam(defaultValue = "") @Size(max = 100) String recherche,
			@RequestParam(defaultValue = "0") @Min(0) int page) {
		var resultat = comptes.lister(recherche, page);
		return new PageComptes(resultat.map(CompteVue::de).getContent(), page, resultat.getTotalPages(),
				resultat.getTotalElements());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	CompteCree creer(@Valid @RequestBody NouveauCompte n) {
		String provisoire = comptes.genererMotDePasse();
		var compte = new Utilisateur(n.nom(), n.prenoms(), n.email(), n.telephone(), n.role(), n.langue());
		return new CompteCree(CompteVue.de(comptes.creer(compte, provisoire, true)), provisoire);
	}

	@PutMapping("/{id}/acces")
	CompteVue modifierAcces(@PathVariable long id, @Valid @RequestBody Acces acces,
			@AuthenticationPrincipal CompteConnecte admin) {
		return CompteVue.de(comptes.modifierAcces(id, acces.role(), acces.actif(), admin.getId()));
	}

	@PostMapping("/{id}/mot-de-passe-provisoire")
	MotDePasseProvisoire reinitialiser(@PathVariable long id, @AuthenticationPrincipal CompteConnecte admin) {
		return new MotDePasseProvisoire(comptes.reinitialiserMotDePasse(id, admin.getId()));
	}

}
