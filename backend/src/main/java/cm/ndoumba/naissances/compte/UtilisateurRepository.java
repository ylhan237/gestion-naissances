package cm.ndoumba.naissances.compte;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

	Optional<Utilisateur> findByEmail(String email);

	@Query("""
			select u from Utilisateur u where u.email ilike :motif escape '\\'
			or concat(u.prenoms, ' ', u.nom, ' ', u.prenoms) ilike :motif escape '\\'""")
	Page<Utilisateur> chercher(String motif, Pageable page);

}
