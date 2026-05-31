package com.alim.alimcomplement.repository;

import com.alim.alimcomplement.entity.Additif;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdditifRepository extends JpaRepository<Additif, Long> {
    Optional<Additif> findByCode(String code);
}
