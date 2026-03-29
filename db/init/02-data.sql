-- db/init/02-data.sql

-- 1. Inseriamo due spettacoli
-- ID 1
INSERT INTO spettacoli (titolo) VALUES ('Il Re Leone');
-- ID 2
INSERT INTO spettacoli (titolo) VALUES ('La Traviata');

-- 2. Inseriamo i settori collegandoli agli spettacoli creati sopra tramite l'ID

-- Settori per "Il Re Leone" (spettacolo_id = 1)
INSERT INTO settori (nome, posti_totali, prezzo_base, spettacolo_id) VALUES ('Platea', 100, 50.00, 1);
INSERT INTO settori (nome, posti_totali, prezzo_base, spettacolo_id) VALUES ('Galleria', 50, 30.00, 1);

-- Settori per "La Traviata" (spettacolo_id = 2)
INSERT INTO settori (nome, posti_totali, prezzo_base, spettacolo_id) VALUES ('Platea', 150, 80.00, 2);
INSERT INTO settori (nome, posti_totali, prezzo_base, spettacolo_id) VALUES ('Palchi', 20, 120.00, 2);
