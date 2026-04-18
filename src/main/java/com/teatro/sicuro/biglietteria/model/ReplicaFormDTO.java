package com.teatro.sicuro.biglietteria.model;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class ReplicaFormDTO {
    
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime dataOra;
    
    private int durataInMinuti;
    
    private List<DisponibilitaFormDTO> disponibilita = new ArrayList<>();
}
