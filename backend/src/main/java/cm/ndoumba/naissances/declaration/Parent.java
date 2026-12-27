package cm.ndoumba.naissances.declaration;

import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
class Parent {

	enum Type {

		PERE, MERE

	}

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Declaration declaration;

	@Enumerated(EnumType.STRING)
	private Type type;

	@Embedded
	private Identite identite;

	protected Parent() {
	}

	Parent(Declaration declaration, Type type) {
		this.declaration = declaration;
		this.type = type;
	}

	Type getType() {
		return type;
	}

	Identite getIdentite() {
		return identite;
	}

	void setIdentite(Identite identite) {
		this.identite = identite;
	}

}
