package com.alim.alimcomplement.repository;

import com.alim.alimcomplement.entity.Entreprise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EntrepriseRepository extends JpaRepository<Entreprise, Long> {
    Optional<Entreprise> findBySiret(String siret);
    Optional<Entreprise> findFirstByNom(String nom);
}
