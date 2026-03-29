-- db/init/01-schema.sql
CREATE TABLE IF NOT EXISTS spettacoli (
  id BIGSERIAL PRIMARY KEY,
  titolo VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS settori (
  id BIGSERIAL PRIMARY KEY,
  nome VARCHAR(255) NOT NULL,
  posti_totali INTEGER NOT NULL,
  prezzo_base DECIMAL(10,2) NOT NULL,
  spettacolo_id BIGINT REFERENCES spettacoli(id) ON DELETE CASCADE
);
