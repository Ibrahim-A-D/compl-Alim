package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "declaration")
@Getter
@Setter
@NoArgsConstructor
public class Declaration {

    @Id
    private Long id;

    @Column(name = "numero_declaration_teleicare", columnDefinition = "TEXT")
    private String numeroDeclarationTeleicare;

    @Column(name = "article_procedure", columnDefinition = "TEXT")
    private String articleProcedure;

    @Column(columnDefinition = "TEXT")
    private String decision;

    @Column(name = "date_decision")
    private OffsetDateTime dateDecision;

    @Column(name = "date_retrait")
    private LocalDate dateRetrait;

    @Column(name = "nom_commercial", columnDefinition = "TEXT")
    private String nomCommercial;

    @Column(columnDefinition = "TEXT")
    private String gamme;

    @Column(name = "forme_galenique", columnDefinition = "TEXT")
    private String formeGalenique;

    @Column(name = "dose_journaliere", columnDefinition = "TEXT")
    private String doseJournaliere;

    @Column(name = "mode_emploi", columnDefinition = "TEXT")
    private String modeEmploi;

    @Column(name = "mises_en_garde", columnDefinition = "TEXT")
    private String misesEnGarde;

    @Column(name = "objectif_effet", columnDefinition = "TEXT")
    private String objectifEffet;

    @Column(columnDefinition = "TEXT")
    private String aromes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entreprise_id")
    private Entreprise entreprise;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marque_id")
    private Marque marque;

    @OneToMany(mappedBy = "declaration", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeclarationPlante> plantes = new ArrayList<>();

    @OneToMany(mappedBy = "declaration", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DeclarationSubstance> substances = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "declaration_additif",
            joinColumns = @JoinColumn(name = "declaration_id"),
            inverseJoinColumns = @JoinColumn(name = "additif_id"))
    private Set<Additif> additifs = new HashSet<>();

    @ManyToMany
    @JoinTable(name = "declaration_population",
            joinColumns = @JoinColumn(name = "declaration_id"),
            inverseJoinColumns = @JoinColumn(name = "population_id"))
    private Set<PopulationCible> populationsCibles = new HashSet<>();
}