package com.teatro.sicuro.biglietteria.model;

import java.util.List;

public record RichiestaAcquistoDTO(
    Long replicaId,
    List<ArticoloAcquistoDTO> articoli
) {}
