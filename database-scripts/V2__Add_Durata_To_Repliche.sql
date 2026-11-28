-- ====================================================================
-- MIGRATION SCRIPT V2
-- Aggiunge la durata alle repliche e aggiorna i dati esistenti.
-- ====================================================================

-- Passo 1: Aggiunge la colonna 'durata_in_minuti' alla tabella esistente.
-- Mettiamo un valore di default (es. 120 minuti) per non avere errori
-- nel caso la tabella contenga già dati.
ALTER TABLE repliche ADD COLUMN IF NOT EXISTS durata_in_minuti INT NOT NULL DEFAULT 120;

-- Passo 2: Aggiorna le repliche di esempio con durate più realistiche.
-- (Assumendo che gli ID delle repliche siano 1, 2, 3, 4 come nello script di popolamento)
UPDATE repliche SET durata_in_minuti = 110 WHERE id IN (1, 2); -- Durata per "Lo Schiaccianoci"
UPDATE repliche SET durata_in_minuti = 140 WHERE id IN (3, 4); -- Durata per "Amleto"

-- Passo 3: Rimuove il valore di default dalla colonna, in modo che le nuove
-- repliche create dal codice richiederanno obbligatoriamente un valore.
ALTER TABLE repliche ALTER COLUMN durata_in_minuti DROP DEFAULT;

-- Messaggio di conferma
SELECT 'Migration V2 completed successfully: durata_in_minuti added to repliche.' AS status;
