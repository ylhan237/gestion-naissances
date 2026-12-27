package cm.ndoumba.naissances.declaration;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface HistoriqueRepository extends JpaRepository<Historique, Long> {

	@Query("select h from Historique h join fetch h.utilisateur where h.declarationId = :declaration order by h.id")
	List<Historique> deLaDeclaration(long declaration);

}
