package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "population_cible",
        uniqueConstraints = @UniqueConstraint(columnNames = "libelle"))
@Getter
@Setter
@NoArgsConstructor
public class PopulationCible {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String libelle;

    public PopulationCible(String libelle) {
        this.libelle = libelle;
    }
}
