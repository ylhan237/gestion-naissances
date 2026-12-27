package cm.ndoumba.naissances.compte;

import java.time.Instant;
import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Utilisateur {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String nom;

	private String prenoms;

	private String email;

	private String telephone;

	private String motDePasseHash;

	private boolean motDePasseProvisoire;

	@Enumerated(EnumType.STRING)
	private Role role;

	@Enumerated(EnumType.STRING)
	private Langue langue;

	private boolean actif = true;

	// Lecture seule : ProtectionConnexion l'écrit directement en SQL
	@Column(name = "bloque_jusqu_a", insertable = false, updatable = false)
	private Instant bloqueJusquA;

	protected Utilisateur() {
	}

	public Utilisateur(String nom, String prenoms, String email, String telephone, Role role, Langue langue) {
		this.nom = nom.strip();
		this.prenoms = prenoms.strip();
		this.email = normaliserEmail(email);
		this.telephone = telephone;
		this.role = role;
		this.langue = (langue != null) ? langue : Langue.FR;
	}

	public static String normaliserEmail(String email) {
		return email.strip().toLowerCase(Locale.ROOT);
	}

	public void definirMotDePasse(String hash, boolean provisoire) {
		this.motDePasseHash = hash;
		this.motDePasseProvisoire = provisoire;
	}

	public void modifierAcces(Role role, boolean actif) {
		this.role = role;
		this.actif = actif;
	}

	public boolean estBloque() {
		return bloqueJusquA != null && bloqueJusquA.isAfter(Instant.now());
	}

	public Long getId() {
		return id;
	}

	public String getNom() {
		return nom;
	}

	public String getPrenoms() {
		return prenoms;
	}

	public String getEmail() {
		return email;
	}

	public String getTelephone() {
		return telephone;
	}

	public String getMotDePasseHash() {
		return motDePasseHash;
	}

	public boolean isMotDePasseProvisoire() {
		return motDePasseProvisoire;
	}

	public Role getRole() {
		return role;
	}

	public Langue getLangue() {
		return langue;
	}

	public boolean isActif() {
		return actif;
	}

}
