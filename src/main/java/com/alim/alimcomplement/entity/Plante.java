package com.alim.alimcomplement.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "plante",
        uniqueConstraints = @UniqueConstraint(columnNames = "nom_latin"))
@Getter
@Setter
@NoArgsConstructor
public class Plante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom_latin")
    private String nomLatin;

    private String famille;

    public Plante(String nomLatin) {
        this.nomLatin = nomLatin;
    }
}
