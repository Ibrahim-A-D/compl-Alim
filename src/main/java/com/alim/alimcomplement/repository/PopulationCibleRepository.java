package com.alim.alimcomplement.repository;

import com.alim.alimcomplement.entity.PopulationCible;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PopulationCibleRepository extends JpaRepository<PopulationCible, Long> {
    Optional<PopulationCible> findByLibelle(String libelle);
}
