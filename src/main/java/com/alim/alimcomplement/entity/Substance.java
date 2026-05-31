package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "substance",
        uniqueConstraints = @UniqueConstraint(columnNames = "nom"))
@Getter
@Setter
@NoArgsConstructor
public class Substance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;
    public Substance(String nom) {
        this.nom = nom;
    }
}
