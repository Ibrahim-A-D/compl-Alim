package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "entreprise",
        uniqueConstraints = @UniqueConstraint(columnNames = "siret"))
@Getter
@Setter
@NoArgsConstructor
public class Entreprise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;

    @Column(length = 14)
    private String siret;

    private String vat;

    @Column(name = "code_postal")
    private String codePostal;

    private String pays;
}