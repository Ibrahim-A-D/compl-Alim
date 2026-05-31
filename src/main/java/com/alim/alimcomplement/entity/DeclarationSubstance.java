package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "declaration_substance")
@Getter
@Setter
@NoArgsConstructor
public class DeclarationSubstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "declaration_id")
    private Declaration declaration;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "substance_id")
    private Substance substance;

    @Column(name = "quantite_par_djr")
    private BigDecimal quantiteParDjr;

    private String unite;
}