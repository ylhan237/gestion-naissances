package cm.ndoumba.naissances.acte;

import java.time.LocalDate;

import cm.ndoumba.naissances.declaration.Contenu;

/** Copie figée de tout ce qui est écrit sur l'acte. Un changement ailleurs dans la base ne l'atteint pas. */
record ContenuActe(String numero, LocalDate etabliLe, String referenceDeclaration, Mairie mairie,
		Contenu declaration, Signataire secretaire, Signataire officier) {
}
