-- ===================================================================
-- SCHEMA DATABASE BIGLIETTERIA
-- Definisce la struttura di tutte le tabelle.
-- ===================================================================

-- Tabella per gli utenti, gestita dall'applicazione
CREATE TABLE IF NOT EXISTS utenti (
    id VARCHAR(255) PRIMARY KEY,
    username VARCHAR(255),
    email VARCHAR(255) UNIQUE
);

-- Tabella per i settori fisici del teatro
CREATE TABLE IF NOT EXISTS settori (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255) NOT NULL UNIQUE
);

-- Tabella per gli spettacoli generici
CREATE TABLE IF NOT EXISTS spettacoli (
    id BIGSERIAL PRIMARY KEY,
    titolo VARCHAR(255),
    descrizione TEXT
);

-- Tabella per le singole date/ore di uno spettacolo (repliche)
CREATE TABLE IF NOT EXISTS repliche (
    id BIGSERIAL PRIMARY KEY,
    data_ora TIMESTAMP NOT NULL,
    durata_in_minuti INT NOT NULL, -- Durata dello spettacolo in minuti
    spettacolo_id BIGINT NOT NULL,
    CONSTRAINT fk_repliche_spettacolo FOREIGN KEY (spettacolo_id) REFERENCES spettacoli (id) ON DELETE CASCADE
);

-- Tabella ponte per definire posti e prezzi per ogni settore di ogni replica
CREATE TABLE IF NOT EXISTS disponibilita_settori (
    id BIGSERIAL PRIMARY KEY,
    posti_disponibili INT NOT NULL,
    prezzo NUMERIC(19, 2) NOT NULL,
    replica_id BIGINT NOT NULL,
    settore_id BIGINT NOT NULL,
    CONSTRAINT fk_disponibilita_replica FOREIGN KEY (replica_id) REFERENCES repliche (id) ON DELETE CASCADE,
    CONSTRAINT fk_disponibilita_settore FOREIGN KEY (settore_id) REFERENCES settori (id) ON DELETE CASCADE,
    CONSTRAINT uk_replica_settore UNIQUE (replica_id, settore_id)
);

-- Tabella per gli acquisti (ordini)
CREATE TABLE IF NOT EXISTS acquisti (
    id BIGSERIAL PRIMARY KEY,
    data_acquisto TIMESTAMP NOT NULL,
    utente_id VARCHAR(255) NOT NULL,
    CONSTRAINT fk_acquisti_utente FOREIGN KEY (utente_id) REFERENCES utenti (id) ON DELETE CASCADE
);

-- Tabella per i singoli biglietti venduti
CREATE TABLE IF NOT EXISTS biglietti (
    id BIGSERIAL PRIMARY KEY,
    prezzo_pagato NUMERIC(19, 2) NOT NULL,
    qr_code VARCHAR(255) NOT NULL UNIQUE,
    acquisto_id BIGINT NOT NULL,
    disponibilita_settore_id BIGINT NOT NULL,
    CONSTRAINT fk_biglietti_acquisto FOREIGN KEY (acquisto_id) REFERENCES acquisti (id) ON DELETE CASCADE,
    CONSTRAINT fk_biglietti_disponibilita FOREIGN KEY (disponibilita_settore_id) REFERENCES disponibilita_settori (id) ON DELETE CASCADE
);
