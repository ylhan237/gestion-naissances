package cm.ndoumba.naissances.declaration;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface PieceJointeRepository extends JpaRepository<PieceJointe, Long> {

	List<PieceJointe> findByDeclarationIdOrderById(Long declarationId);

	Optional<PieceJointe> findByIdAndDeclarationId(Long id, Long declarationId);

}
