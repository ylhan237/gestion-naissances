package cm.ndoumba.naissances.declaration;

import java.util.Collection;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface DeclarationRepository extends JpaRepository<Declaration, Long> {

	/** Réserve la ligne jusqu'à la fin de la transaction : deux agents passent l'un après l'autre. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select d from Declaration d where d.id = :id")
	Optional<Declaration> reserver(long id);

	@Query("""
			select d from Declaration d where d.saisieParId = :parent
			and d.canal = cm.ndoumba.naissances.declaration.Canal.EN_LIGNE and d.statut in :statuts""")
	Page<Declaration> duParent(long parent, Collection<Statut> statuts, Pageable page);

	/**
	 * Le brouillon d'un parent reste privé, celui du guichet appartient à la mairie. La recherche porte sur la
	 * référence et les noms de l'enfant et de la mère, dans un sens ou dans l'autre.
	 */
	@Query("""
			select d from Declaration d where d.statut in :statuts
			and (d.statut <> cm.ndoumba.naissances.declaration.Statut.BROUILLON
			or d.canal = cm.ndoumba.naissances.declaration.Canal.GUICHET)
			and (d.reference ilike :motif escape '\\'
			or concat(coalesce(d.enfant.prenoms, ''), ' ', coalesce(d.enfant.nom, ''), ' ',
			coalesce(d.enfant.prenoms, '')) ilike :motif escape '\\'
			or exists (select 1 from Parent p where p.declaration = d
			and p.type = cm.ndoumba.naissances.declaration.Parent.Type.MERE
			and concat(coalesce(p.identite.prenoms, ''), ' ', coalesce(p.identite.nom, ''), ' ',
			coalesce(p.identite.prenoms, '')) ilike :motif escape '\\'))""")
	Page<Declaration> deLaMairie(Collection<Statut> statuts, String motif, Pageable page);

	@Query("""
			select count(d) from Declaration d where d.saisieParId = :compte
			and d.statut = cm.ndoumba.naissances.declaration.Statut.BROUILLON""")
	long compterBrouillons(long compte);

}
