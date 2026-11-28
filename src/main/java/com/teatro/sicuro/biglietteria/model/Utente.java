package com.teatro.sicuro.biglietteria.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "utenti")
@Data
@NoArgsConstructor
public class Utente {

    @Id
    private String id; // Corrisponde all'UUID di Keycloak

    private String username;

    private String email;

    public Utente(String id, String username, String email) {
        this.id = id;
        this.username = username;
        this.email = email;
    }
}