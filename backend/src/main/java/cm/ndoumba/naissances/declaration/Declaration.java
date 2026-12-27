package cm.ndoumba.naissances.declaration;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Version;

@Entity
public class Declaration {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private String reference;

	@Enumerated(EnumType.STRING)
	private Statut statut = Statut.BROUILLON;

	@Enumerated(EnumType.STRING)
	private Canal canal;

	private Long saisieParId;

	@Version
	private long version;

	private Instant creeLe = Instant.now();

	private Instant modifieeLe = creeLe;

	private Instant soumiseLe;

	@Embedded
	private Declarant declarant;

	@Embedded
	private Enfant enfant;

	private Boolean pereDeclare;

	@OneToMany(mappedBy = "declaration", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Parent> parents = new ArrayList<>();

	protected Declaration() {
	}

	Declaration(String reference, Canal canal, Long saisieParId) {
		this.reference = reference;
		this.canal = canal;
		this.saisieParId = saisieParId;
	}

	void remplir(Contenu c) {
		declarant = c.declarant();
		enfant = c.enfant();
		pereDeclare = c.pereDeclare();
		remplirParent(Parent.Type.MERE, c.mere());
		remplirParent(Parent.Type.PERE, c.pere());
		modifieeLe = Instant.now();
	}

	private void remplirParent(Parent.Type type, Identite identite) {
		if (identite == null) {
			parents.removeIf(p -> p.getType() == type);
			return;
		}
		parents.stream().filter(p -> p.getType() == type).findFirst().orElseGet(() -> {
			var parent = new Parent(this, type);
			parents.add(parent);
			return parent;
		}).setIdentite(identite);
	}

	void passerA(Statut nouveau) {
		statut = nouveau;
		modifieeLe = Instant.now();
		// La date du premier envoi compte pour le délai légal, une correction ne la change pas
		if (nouveau == Statut.SOUMISE && soumiseLe == null) {
			soumiseLe = modifieeLe;
		}
	}

	Contenu contenu() {
		return new Contenu(declarant, enfant, pereDeclare, identite(Parent.Type.MERE), identite(Parent.Type.PERE));
	}

	private Identite identite(Parent.Type type) {
		return parents.stream().filter(p -> p.getType() == type).map(Parent::getIdentite)
			.filter(Objects::nonNull).findFirst().orElse(null);
	}

	public Long getId() {
		return id;
	}

	public String getReference() {
		return reference;
	}

	public Statut getStatut() {
		return statut;
	}

	public Canal getCanal() {
		return canal;
	}

	public Long getSaisieParId() {
		return saisieParId;
	}

	public long getVersion() {
		return version;
	}

	public Instant getCreeLe() {
		return creeLe;
	}

	public Instant getModifieeLe() {
		return modifieeLe;
	}

	public Instant getSoumiseLe() {
		return soumiseLe;
	}

}
