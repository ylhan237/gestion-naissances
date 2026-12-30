package cm.ndoumba.naissances.declaration;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.Year;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cm.ndoumba.naissances.acte.ActeService;
import cm.ndoumba.naissances.acte.Signataire;
import cm.ndoumba.naissances.commun.Recherche;
import cm.ndoumba.naissances.commun.RegleException;
import cm.ndoumba.naissances.compte.CompteConnecte;
import cm.ndoumba.naissances.compte.Role;
import cm.ndoumba.naissances.compte.Utilisateur;
import cm.ndoumba.naissances.compte.UtilisateurRepository;
import cm.ndoumba.naissances.declaration.DeclarationVue.EtapeVue;
import cm.ndoumba.naissances.declaration.DeclarationVue.PageDeclarations;
import cm.ndoumba.naissances.declaration.DeclarationVue.PieceVue;
import cm.ndoumba.naissances.declaration.DeclarationVue.Resume;

@Service
@Transactional
class DeclarationService {

	private static final String CARACTERES = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

	private static final int PAR_PAGE = 20;

	private static final int BROUILLONS_MAX = 10;

	private final DeclarationRepository declarations;

	private final HistoriqueRepository historique;

	private final PieceJointeRepository pieces;

	private final UtilisateurRepository utilisateurs;

	private final ControleDossier controle;

	private final ActeService actes;

	private final Metriques metriques;

	private final SecureRandom hasard = new SecureRandom();

	DeclarationService(DeclarationRepository declarations, HistoriqueRepository historique,
			PieceJointeRepository pieces, UtilisateurRepository utilisateurs, ControleDossier controle, ActeService actes,
			Metriques metriques) {
		this.declarations = declarations;
		this.historique = historique;
		this.pieces = pieces;
		this.utilisateurs = utilisateurs;
		this.controle = controle;
		this.actes = actes;
		this.metriques = metriques;
	}

	DeclarationVue creer(Contenu contenu, CompteConnecte compte) {
		if (compte.getRole() == Role.OFFICIER) {
			throw interdit();
		}
		if (compte.getRole() == Role.PARENT && declarations.compterBrouillons(compte.getId()) >= BROUILLONS_MAX) {
			throw new RegleException(HttpStatus.CONFLICT, "TROP_DE_BROUILLONS",
					"Terminez un de vos " + BROUILLONS_MAX + " brouillons avant d'en créer un autre");
		}
		controle.verifierPere(contenu);
		var canal = compte.getRole() == Role.AGENT ? Canal.GUICHET : Canal.EN_LIGNE;
		var d = new Declaration(nouvelleReference(), canal, compte.getId());
		d.remplir(contenu);
		declarations.saveAndFlush(d);
		tracer(d, null, null, compte);
		return vue(d, compte);
	}

	@Transactional(readOnly = true)
	DeclarationVue lire(long id, CompteConnecte compte) {
		return vue(visible(declarations.findById(id).orElse(null), compte), compte);
	}

	@Transactional(readOnly = true)
	PageDeclarations lister(Statut statut, String recherche, int page, CompteConnecte compte) {
		var statuts = Acces.statutsVisibles(compte.getRole());
		if (statut != null) {
			statuts.retainAll(List.of(statut));
		}
		Page<Declaration> resultat;
		if (compte.getRole() == Role.PARENT) {
			resultat = declarations.duParent(compte.getId(), statuts,
					PageRequest.of(page, PAR_PAGE, Sort.by("id").descending()));
		}
		else {
			// File d'attente : la plus ancienne d'abord. Dossiers décidés ou recherche : la plus récente d'abord
			boolean attente = recherche.isBlank() && statuts.stream().noneMatch(Statut::decide);
			var tri = attente ? Sort.by("soumiseLe", "id") : Sort.by("modifieeLe", "id").descending();
			resultat = declarations.deLaMairie(statuts, Recherche.motif(recherche), PageRequest.of(page, PAR_PAGE, tri));
		}
		return new PageDeclarations(resultat.map(Resume::de).getContent(), page, resultat.getTotalPages(),
				resultat.getTotalElements());
	}

	DeclarationVue modifier(long id, long version, Contenu contenu, CompteConnecte compte) {
		var d = reserverPourModifier(id, compte);
		verifierVersion(d, version);
		controle.verifierPere(contenu);
		if (d.getStatut() != Statut.BROUILLON) {
			// Un dossier déjà envoyé une fois doit rester complet
			controle.verifierContenu(contenu);
		}
		d.remplir(contenu);
		declarations.saveAndFlush(d);
		return vue(d, compte);
	}

	DeclarationVue agir(long id, Action action, long version, String commentaire, CompteConnecte compte) {
		var d = reserver(id, compte);
		if (!Acces.peutFaire(compte, d, action)) {
			throw interdit();
		}
		verifierVersion(d, version);
		if (!action.departs.contains(d.getStatut())) {
			throw new RegleException(HttpStatus.CONFLICT, "ACTION_IMPOSSIBLE",
					"Action impossible au statut " + d.getStatut());
		}
		String motif = commentaire == null || commentaire.isBlank() ? null : commentaire.strip();
		if (action.motifObligatoire && motif == null) {
			throw new RegleException(HttpStatus.BAD_REQUEST, "MOTIF_OBLIGATOIRE", "Le motif est obligatoire");
		}
		if (action == Action.SOUMETTRE) {
			controle.verifierEnvoi(d.contenu(), pieces.findByDeclarationIdOrderById(id), d.getSoumiseLe());
		}
		var ancien = d.getStatut();
		d.passerA(action.arrivee);
		declarations.saveAndFlush(d);
		tracer(d, ancien, motif, compte);
		if (action == Action.VALIDER) {
			etablirActe(d, compte);
		}
		metriques.compter(action);
		return vue(d, compte);
	}

	// Le secrétaire est l'agent qui a transmis le dossier : c'est lui qui l'a contresigné
	private void etablirActe(Declaration d, CompteConnecte compte) {
		var transmission = historique.deLaDeclaration(d.getId()).stream()
			.filter(h -> h.getNouveauStatut() == Statut.TRANSMISE)
			.reduce((premiere, derniere) -> derniere)
			.orElseThrow();
		actes.etablir(d.getId(), d.getReference(), d.contenu(),
				signataire(transmission.getUtilisateur(), transmission.getCreeLe()),
				signataire(utilisateurs.findById(compte.getId()).orElseThrow(), d.getModifieeLe()));
	}

	private static Signataire signataire(Utilisateur u, Instant signeLe) {
		return new Signataire(u.getId(), nomComplet(u), signeLe);
	}

	private static String nomComplet(Utilisateur u) {
		return u.getPrenoms() + " " + u.getNom();
	}

	Declaration reserverPourModifier(long id, CompteConnecte compte) {
		var d = reserver(id, compte);
		if (!Acces.peutModifier(compte, d)) {
			throw interdit();
		}
		if (!d.getStatut().modifiable()) {
			throw new RegleException(HttpStatus.CONFLICT, "NON_MODIFIABLE",
					"La déclaration ne peut plus être modifiée au statut " + d.getStatut());
		}
		return d;
	}

	// 404 et non 403 : on ne révèle pas que le dossier d'un autre existe
	Declaration visible(Declaration d, CompteConnecte compte) {
		if (d == null || !Acces.peutVoir(compte, d)) {
			throw new RegleException(HttpStatus.NOT_FOUND, "DECLARATION_INTROUVABLE", "Déclaration introuvable");
		}
		return d;
	}

	private Declaration reserver(long id, CompteConnecte compte) {
		return visible(declarations.reserver(id).orElse(null), compte);
	}

	private static void verifierVersion(Declaration d, long version) {
		if (d.getVersion() != version) {
			throw new RegleException(HttpStatus.CONFLICT, "VERSION_PERIMEE",
					"Le dossier a changé entre-temps, rechargez-le");
		}
	}

	private static RegleException interdit() {
		return new RegleException(HttpStatus.FORBIDDEN, "ACTION_INTERDITE", "Votre rôle ne permet pas cette action");
	}

	private void tracer(Declaration d, Statut ancien, String commentaire, CompteConnecte compte) {
		historique.save(new Historique(d.getId(), utilisateurs.getReferenceById(compte.getId()), ancien,
				d.getStatut(), commentaire));
	}

	private DeclarationVue vue(Declaration d, CompteConnecte compte) {
		boolean parent = compte.getRole() == Role.PARENT;
		var etapes = historique.deLaDeclaration(d.getId()).stream().map(h -> new EtapeVue(h.getAncienStatut(),
				h.getNouveauStatut(), h.getCommentaire(), h.getCreeLe(),
				parent ? null : nomComplet(h.getUtilisateur()))).toList();
		return new DeclarationVue(d.getId(), d.getReference(), d.getStatut(), d.getCanal(), d.getVersion(),
				d.getCreeLe(), d.getModifieeLe(), d.getSoumiseLe(), d.contenu(),
				pieces.findByDeclarationIdOrderById(d.getId()).stream().map(PieceVue::de).toList(), etapes,
				d.getStatut().modifiable() && Acces.peutModifier(compte, d), Acces.actionsPossibles(compte, d),
				actes.deLaDeclaration(d.getId()).orElse(null));
	}

	private String nouvelleReference() {
		var reference = new StringBuilder("D-" + Year.now() + "-");
		hasard.ints(8, 0, CARACTERES.length()).forEach(i -> reference.append(CARACTERES.charAt(i)));
		return reference.toString();
	}

}
