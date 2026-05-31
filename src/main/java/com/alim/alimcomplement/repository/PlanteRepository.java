package com.alim.alimcomplement.repository;

import com.alim.alimcomplement.entity.Plante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PlanteRepository extends JpaRepository<Plante, Long> {
    Optional<Plante> findByNomLatin(String nomLatin);
}
