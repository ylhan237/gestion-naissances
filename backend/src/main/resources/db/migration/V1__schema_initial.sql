-- Schéma initial. Voir docs/02-modele-donnees.md.

CREATE TABLE utilisateur (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom               VARCHAR(100) NOT NULL,
    prenoms           VARCHAR(150) NOT NULL,
    email             VARCHAR(254) NOT NULL,
    telephone         VARCHAR(20),
    mot_de_passe_hash VARCHAR(255) NOT NULL,
    role              VARCHAR(20)  NOT NULL CHECK (role IN ('PARENT', 'AGENT', 'OFFICIER', 'ADMIN')),
    langue            VARCHAR(2)   NOT NULL DEFAULT 'FR' CHECK (langue IN ('FR', 'EN')),
    actif             BOOLEAN      NOT NULL DEFAULT TRUE,
    cree_le           TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Deux comptes ne peuvent pas différer seulement par les majuscules
CREATE UNIQUE INDEX utilisateur_email_unique ON utilisateur (lower(email));

CREATE TABLE declaration (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reference            VARCHAR(20) NOT NULL UNIQUE,
    statut               VARCHAR(20) NOT NULL DEFAULT 'BROUILLON'
        CHECK (statut IN ('BROUILLON', 'SOUMISE', 'EN_VERIFICATION', 'A_CORRIGER', 'TRANSMISE', 'VALIDEE', 'REJETEE')),
    canal                VARCHAR(10) NOT NULL CHECK (canal IN ('EN_LIGNE', 'GUICHET')),
    saisie_par_id        BIGINT      NOT NULL REFERENCES utilisateur (id),
    version              BIGINT      NOT NULL DEFAULT 0,
    cree_le              TIMESTAMPTZ NOT NULL DEFAULT now(),
    soumise_le           TIMESTAMPTZ,

    declarant_nom        VARCHAR(100),
    declarant_prenoms    VARCHAR(150),
    declarant_qualite    VARCHAR(10) CHECK (declarant_qualite IN ('PERE', 'MERE', 'AUTRE')),
    declarant_telephone  VARCHAR(20),

    enfant_nom           VARCHAR(100),
    enfant_prenoms       VARCHAR(150),
    enfant_sexe          VARCHAR(1) CHECK (enfant_sexe IN ('F', 'M')),
    date_naissance       DATE,
    heure_naissance      TIME,
    lieu_naissance       VARCHAR(150),
    etablissement_sante  VARCHAR(150),

    -- Vrai seulement si les parents sont mariés ou si le père a reconnu l'enfant
    pere_declare         BOOLEAN,

    -- Un brouillon peut être incomplet, une déclaration envoyée ne le peut pas
    CONSTRAINT declaration_complete CHECK (
        statut = 'BROUILLON'
        OR num_nulls(soumise_le, declarant_nom, declarant_qualite, declarant_telephone, enfant_nom, enfant_prenoms,
                     enfant_sexe, date_naissance, heure_naissance, lieu_naissance, pere_declare) = 0
    )
);

CREATE INDEX declaration_statut_idx ON declaration (statut, soumise_le);
CREATE INDEX declaration_saisie_par_idx ON declaration (saisie_par_id);

CREATE TABLE parent (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    declaration_id         BIGINT      NOT NULL REFERENCES declaration (id) ON DELETE CASCADE,
    type                   VARCHAR(10) NOT NULL CHECK (type IN ('PERE', 'MERE')),
    nom                    VARCHAR(100),
    prenoms                VARCHAR(150),
    date_naissance         DATE,
    lieu_naissance         VARCHAR(150),
    nationalite            VARCHAR(80),
    profession             VARCHAR(120),
    domicile               VARCHAR(200),
    numero_piece_identite  VARCHAR(50),
    -- Un seul père et une seule mère par déclaration
    CONSTRAINT parent_type_unique UNIQUE (declaration_id, type)
);

CREATE TABLE piece_jointe (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    declaration_id  BIGINT       NOT NULL REFERENCES declaration (id) ON DELETE CASCADE,
    type            VARCHAR(30)  NOT NULL
        CHECK (type IN ('CERTIFICAT_NAISSANCE', 'PIECE_IDENTITE_PERE', 'PIECE_IDENTITE_MERE', 'AUTRE')),
    nom_fichier     VARCHAR(255) NOT NULL,
    type_mime       VARCHAR(100) NOT NULL,
    taille          BIGINT       NOT NULL CHECK (taille > 0),
    sha256          VARCHAR(64)  NOT NULL,
    cle_stockage    VARCHAR(255) NOT NULL UNIQUE,
    ajoutee_le      TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX piece_jointe_declaration_idx ON piece_jointe (declaration_id);

CREATE TABLE acte_naissance (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    declaration_id       BIGINT       NOT NULL UNIQUE REFERENCES declaration (id),
    annee                INTEGER      NOT NULL,
    numero_ordre         INTEGER      NOT NULL CHECK (numero_ordre > 0),
    secretaire_id        BIGINT       NOT NULL REFERENCES utilisateur (id),
    secretaire_signe_le  TIMESTAMPTZ  NOT NULL,
    officier_id          BIGINT       NOT NULL REFERENCES utilisateur (id),
    officier_signe_le    TIMESTAMPTZ  NOT NULL,
    etabli_le            DATE         NOT NULL,
    contenu              JSONB        NOT NULL,
    jeton_verification   VARCHAR(64)  NOT NULL UNIQUE,
    pdf_cle_stockage     VARCHAR(255) NOT NULL,
    pdf_sha256           VARCHAR(64)  NOT NULL,
    CONSTRAINT acte_numero_unique UNIQUE (annee, numero_ordre),
    CONSTRAINT acte_deux_signataires CHECK (secretaire_id <> officier_id)
);

CREATE TABLE historique (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    declaration_id  BIGINT      NOT NULL REFERENCES declaration (id),
    utilisateur_id  BIGINT      NOT NULL REFERENCES utilisateur (id),
    ancien_statut   VARCHAR(20),
    nouveau_statut  VARCHAR(20) NOT NULL,
    commentaire     TEXT,
    cree_le         TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT historique_motif_obligatoire CHECK (
        nouveau_statut NOT IN ('A_CORRIGER', 'REJETEE') OR length(trim(coalesce(commentaire, ''))) > 0
    )
);

CREATE INDEX historique_declaration_idx ON historique (declaration_id, cree_le);

-- Dernier numéro attribué par année : contrairement à une séquence, pas de trou en cas d'annulation
CREATE TABLE compteur_acte (
    annee           INTEGER PRIMARY KEY,
    dernier_numero  INTEGER NOT NULL CHECK (dernier_numero >= 0)
);

-- Un acte établi et une ligne d'historique ne se modifient pas et ne se suppriment pas
CREATE FUNCTION interdire_modification() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'La table % est en ajout seul', TG_TABLE_NAME;
END;
$$;

CREATE TRIGGER acte_naissance_immuable BEFORE UPDATE OR DELETE OR TRUNCATE ON acte_naissance
    FOR EACH STATEMENT EXECUTE FUNCTION interdire_modification();

CREATE TRIGGER historique_immuable BEFORE UPDATE OR DELETE OR TRUNCATE ON historique
    FOR EACH STATEMENT EXECUTE FUNCTION interdire_modification();
