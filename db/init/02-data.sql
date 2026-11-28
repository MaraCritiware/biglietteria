-- ===================================================================
-- DATI DI ESEMPIO PER IL DATABASE BIGLIETTERIA
-- ===================================================================

-- Pulisce le tabelle prima di inserire nuovi dati per evitare duplicati
TRUNCATE TABLE biglietti, acquisti, disponibilita_settori, repliche, settori, spettacoli, utenti RESTART IDENTITY CASCADE;

-- Crea i settori fisici del teatro
INSERT INTO settori (nome) VALUES
('Platea'),
('Galleria'),
('Palco Laterale');

-- Crea gli spettacoli generici
INSERT INTO spettacoli (titolo, descrizione) VALUES
('Lo Schiaccianoci', 'Il celebre balletto di Pëtr Il''ič Čajkovskij, una favola natalizia per tutta la famiglia.'),
('Amleto', 'La tragedia shakespeariana sulla vendetta, la follia e la corruzione morale alla corte di Danimarca.');

-- Crea le date (Repliche) per gli spettacoli, INCLUDENDO LA DURATA
INSERT INTO repliche (spettacolo_id, data_ora, durata_in_minuti) VALUES
(1, '2024-12-22 21:00:00', 110), -- Replica 1 (Schiaccianoci)
(1, '2024-12-23 21:00:00', 110), -- Replica 2 (Schiaccianoci)
(2, '2025-01-18 20:30:00', 180), -- Replica 3 (Amleto)
(2, '2025-01-19 18:00:00', 180); -- Replica 4 (Amleto, pomeridiana)

-- Imposta posti e prezzi per ogni settore di ogni replica
-- Posti per la Replica 1 (Schiaccianoci del 22/12)
INSERT INTO disponibilita_settori (replica_id, settore_id, posti_disponibili, prezzo) VALUES
(1, 1, 150, 65.00), -- Platea
(1, 2, 250, 40.00), -- Galleria
(1, 3, 20, 80.00);  -- Palco Laterale

-- Posti per la Replica 2 (Schiaccianoci del 23/12)
INSERT INTO disponibilita_settori (replica_id, settore_id, posti_disponibili, prezzo) VALUES
(2, 1, 120, 65.00), -- Platea
(2, 2, 200, 40.00), -- Galleria
(2, 3, 15, 80.00);  -- Palco Laterale

-- Posti per la Replica 3 (Amleto del 18/01)
INSERT INTO disponibilita_settori (replica_id, settore_id, posti_disponibili, prezzo) VALUES
(3, 1, 100, 50.00), -- Platea
(3, 2, 180, 30.00), -- Galleria
(3, 3, 0, 70.00);   -- Palco Laterale (SOLD OUT per questo esempio)

-- Posti per la Replica 4 (Amleto del 19/01)
INSERT INTO disponibilita_settori (replica_id, settore_id, posti_disponibili, prezzo) VALUES
(4, 1, 100, 45.00), -- Platea (prezzo più basso per la pomeridiana)
(4, 2, 180, 25.00), -- Galleria
(4, 3, 20, 65.00);  -- Palco Laterale
