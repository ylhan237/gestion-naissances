package cm.ndoumba.naissances.compte;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** La connexion et la déconnexion sont gérées par Spring Security, voir SecuriteConfiguration. */
@RestController
@RequestMapping("/api/auth")
class AuthController {

	// Pas de champ « role » : une inscription publique crée toujours un parent
	record Inscription(@NotBlank @Size(max = 100) String nom, @NotBlank @Size(max = 150) String prenoms,
			@NotBlank @Email @Size(max = 254) String email,
			@Pattern(regexp = "\\+?[0-9]{8,15}") String telephone, @MotDePasse String motDePasse, Langue langue) {
	}

	record ChangementMotDePasse(@NotBlank String actuel, @MotDePasse String nouveau) {
	}

	private final CompteService comptes;

	AuthController(CompteService comptes) {
		this.comptes = comptes;
	}

	@PostMapping("/inscription")
	@ResponseStatus(HttpStatus.CREATED)
	CompteVue inscrire(@Valid @RequestBody Inscription i) {
		var parent = new Utilisateur(i.nom(), i.prenoms(), i.email(), i.telephone(), Role.PARENT, i.langue());
		return CompteVue.de(comptes.creer(parent, i.motDePasse(), false));
	}

	@GetMapping("/moi")
	CompteVue moi(@AuthenticationPrincipal CompteConnecte compte) {
		return CompteVue.de(comptes.trouver(compte.getId()));
	}

	/** Ferme toutes les sessions du compte : il faut se reconnecter avec le nouveau mot de passe. */
	@PostMapping("/mot-de-passe")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void changerMotDePasse(@AuthenticationPrincipal CompteConnecte compte, @Valid @RequestBody ChangementMotDePasse c) {
		comptes.changerMotDePasse(compte.getId(), c.actuel(), c.nouveau());
	}

}
