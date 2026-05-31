package com.alim.alimcomplement.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SubstanceDto(
        String nom,
        @JsonProperty("quantité_par_djr") String quantiteParDjr,
        @JsonProperty("unité") String unite
) {
}
