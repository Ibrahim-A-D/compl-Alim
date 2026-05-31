package com.alim.alimcomplement.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PlanteDto(
        String nom,
        String partie,
        @JsonProperty("preparation") String preparation,
        @JsonProperty("quantité_par_djr") String quantiteParDjr,
        @JsonProperty("unité") String unite
) {
}
