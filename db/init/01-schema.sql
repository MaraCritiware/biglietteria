-- db/init/01-schema.sql
CREATE TABLE IF NOT EXISTS spettacoli (
  id BIGSERIAL PRIMARY KEY,
  titolo VARCHAR(255),
  posti_disponibili INTEGER NOT NULL
);
