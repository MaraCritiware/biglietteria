package com.teatro.sicuro.biglietteria.model;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class DisponibilitaFormDTO {
    private Long settoreId;
    private int posti;
    private BigDecimal prezzo;
}
