package com.alim.alimcomplement.dto;

import com.alim.alimcomplement.entity.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record DeclarationDto(
        Long id,
        String numeroDeclarationTeleicare,
        String articleProcedure,
        String decision,
        OffsetDateTime dateDecision,
        LocalDate dateRetrait,
        String nomCommercial,
        String gamme,
        String formeGalenique,
        String doseJournaliere,
        String modeEmploi,
        String misesEnGarde,
        String objectifEffet,
        String aromes,
        String entrepriseNom,
        String entrepriseSiret,
        String marqueNom,
        List<DeclarationPlanteDto> plantes,
        List<DeclarationSubstanceDto> substances,
        Set<String> additifs,
        Set<String> populationsCibles
) {

    public static DeclarationDto from(Declaration d) {
        return new DeclarationDto(
                d.getId(),
                d.getNumeroDeclarationTeleicare(),
                d.getArticleProcedure(),
                d.getDecision(),
                d.getDateDecision(),
                d.getDateRetrait(),
                d.getNomCommercial(),
                d.getGamme(),
                d.getFormeGalenique(),
                d.getDoseJournaliere(),
                d.getModeEmploi(),
                d.getMisesEnGarde(),
                d.getObjectifEffet(),
                d.getAromes(),
                d.getEntreprise() != null ? d.getEntreprise().getNom() : null,
                d.getEntreprise() != null ? d.getEntreprise().getSiret() : null,
                d.getMarque() != null ? d.getMarque().getNom() : null,
                d.getPlantes().stream().map(DeclarationPlanteDto::from).toList(),
                d.getSubstances().stream().map(DeclarationSubstanceDto::from).toList(),
                d.getAdditifs().stream().map(Additif::getCode).collect(Collectors.toSet()),
                d.getPopulationsCibles().stream().map(PopulationCible::getLibelle).collect(Collectors.toSet())
        );
    }

    public record DeclarationPlanteDto(String nomLatin, String partie, String preparation, String quantiteParDjr, String unite) {
        public static DeclarationPlanteDto from(DeclarationPlante dp) {
            return new DeclarationPlanteDto(
                    dp.getPlante().getNomLatin(),
                    dp.getPartie(),
                    dp.getPreparation(),
                    dp.getQuantiteParDjr() != null ? dp.getQuantiteParDjr().toPlainString() : null,
                    dp.getUnite()
            );
        }
    }

    public record DeclarationSubstanceDto(String nom, String quantiteParDjr, String unite) {
        public static DeclarationSubstanceDto from(DeclarationSubstance ds) {
            return new DeclarationSubstanceDto(
                    ds.getSubstance().getNom(),
                    ds.getQuantiteParDjr() != null ? ds.getQuantiteParDjr().toPlainString() : null,
                    ds.getUnite()
            );
        }
    }
}
