package com.alim.alimcomplement.controller;

import com.alim.alimcomplement.dto.StatItem;
import com.alim.alimcomplement.repository.DeclarationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
public class StatistiqueController {

    private final EntityManager entityManager;

    public StatistiqueController(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @GetMapping("/plantes-frequentes")
    public List<StatItem> plantesFrequentes(@RequestParam(defaultValue = "10") int limit) {
        TypedQuery<StatItem> query = entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(p.nomLatin, COUNT(dp)) " +
                        "FROM DeclarationPlante dp JOIN dp.plante p " +
                        "GROUP BY p.nomLatin ORDER BY COUNT(dp) DESC", StatItem.class);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @GetMapping("/formes-galeniques")
    public List<StatItem> formesGaleniques() {
        return entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(d.formeGalenique, COUNT(d)) " +
                        "FROM Declaration d WHERE d.formeGalenique IS NOT NULL " +
                        "GROUP BY d.formeGalenique ORDER BY COUNT(d) DESC", StatItem.class)
                .getResultList();
    }

    @GetMapping("/decisions-par-article")
    public List<StatItem> decisionsParArticle() {
        return entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(d.articleProcedure, COUNT(d)) " +
                        "FROM Declaration d WHERE d.articleProcedure IS NOT NULL " +
                        "GROUP BY d.articleProcedure ORDER BY COUNT(d) DESC", StatItem.class)
                .getResultList();
    }

    @GetMapping("/top-entreprises")
    public List<StatItem> topEntreprises(@RequestParam(defaultValue = "10") int limit) {
        TypedQuery<StatItem> query = entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(e.nom, COUNT(d)) " +
                        "FROM Declaration d JOIN d.entreprise e " +
                        "GROUP BY e.nom ORDER BY COUNT(d) DESC", StatItem.class);
        query.setMaxResults(limit);
        return query.getResultList();
    }

    @GetMapping("/populations-cibles")
    public List<StatItem> populationsCibles() {
        return entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(pc.libelle, COUNT(d)) " +
                        "FROM Declaration d JOIN d.populationsCibles pc " +
                        "GROUP BY pc.libelle ORDER BY COUNT(d) DESC", StatItem.class)
                .getResultList();
    }

    @GetMapping("/declarations-par-annee")
    public List<StatItem> declarationsParAnnee() {
        List<Object[]> results = entityManager.createNativeQuery(
                "SELECT CAST(y AS CHAR), COUNT(*) FROM " +
                        "(SELECT YEAR(date_decision) AS y FROM declaration WHERE date_decision IS NOT NULL) AS sub " +
                        "GROUP BY y ORDER BY y DESC")
                .getResultList();
        return results.stream()
                .map(r -> new StatItem(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }

    @GetMapping("/repartition-pays")
    public List<StatItem> repartitionPays() {
        return entityManager.createQuery(
                "SELECT new com.alim.alimcomplement.dto.StatItem(e.pays, COUNT(d)) " +
                        "FROM Declaration d JOIN d.entreprise e WHERE e.pays IS NOT NULL " +
                        "GROUP BY e.pays ORDER BY COUNT(d) DESC", StatItem.class)
                .getResultList();
    }
}
