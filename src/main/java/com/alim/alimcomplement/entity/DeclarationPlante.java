package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "declaration_plante")
@Getter
@Setter
@NoArgsConstructor
public class DeclarationPlante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "declaration_id")
    private Declaration declaration;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "plante_id")
    private Plante plante;

    private String partie;

    private String preparation;

    @Column(name = "quantite_par_djr")
    private BigDecimal quantiteParDjr;

    private String unite;
}