-- Change à chaque modification, y compris celle d'un parent de l'enfant : la version avance donc toujours
ALTER TABLE declaration ADD COLUMN modifiee_le TIMESTAMPTZ NOT NULL DEFAULT now();
