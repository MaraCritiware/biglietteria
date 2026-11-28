package com.teatro.sicuro.biglietteria.model;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class SpettacoloFormDTO {
    private String titolo;
    private String descrizione;
    private List<ReplicaFormDTO> repliche = new ArrayList<>();
}
