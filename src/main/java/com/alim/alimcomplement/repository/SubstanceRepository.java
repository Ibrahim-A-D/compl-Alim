package com.alim.alimcomplement.repository;

import com.alim.alimcomplement.entity.Substance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubstanceRepository extends JpaRepository<Substance, Long> {
    Optional<Substance> findByNom(String nom);
}
