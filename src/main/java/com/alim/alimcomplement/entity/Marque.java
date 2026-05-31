package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "marque",
        uniqueConstraints = @UniqueConstraint(columnNames = "nom"))
@Getter
@Setter
@NoArgsConstructor
public class Marque {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nom;

    public Marque(String nom) {
        this.nom = nom;
    }
}