package com.alim.alimcomplement.spec;

import com.alim.alimcomplement.entity.*;
import jakarta.persistence.criteria.Join;
import org.springframework.data.jpa.domain.Specification;

public final class DeclarationSpecs {

    private DeclarationSpecs() {}

    public static Specification<Declaration> nomContient(String nom) {
        return (root, query, cb) ->
                cb.like(cb.lower(root.get("nomCommercial")), "%" + nom.toLowerCase() + "%");
    }

    public static Specification<Declaration> decisionEgale(String decision) {
        return (root, query, cb) ->
                cb.equal(cb.lower(root.get("decision")), decision.toLowerCase());
    }

    public static Specification<Declaration> articleEgale(String article) {
        return (root, query, cb) ->
                cb.equal(root.get("articleProcedure"), article);
    }

    public static Specification<Declaration> formeGaleniqueEgale(String forme) {
        return (root, query, cb) ->
                cb.equal(cb.lower(root.get("formeGalenique")), forme.toLowerCase());
    }

    public static Specification<Declaration> contientPlante(String nomPlante) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Declaration, DeclarationPlante> joinDp = root.join("plantes");
            Join<DeclarationPlante, Plante> joinPlante = joinDp.join("plante");
            return cb.like(cb.lower(joinPlante.get("nomLatin")), "%" + nomPlante.toLowerCase() + "%");
        };
    }

    public static Specification<Declaration> contientAdditif(String codeAdditif) {
        return (root, query, cb) -> {
            query.distinct(true);
            Join<Declaration, Additif> joinAdditif = root.join("additifs");
            return cb.like(cb.lower(joinAdditif.get("code")), "%" + codeAdditif.toLowerCase() + "%");
        };
    }

    public static Specification<Declaration> siretEgale(String siret) {
        return (root, query, cb) -> {
            Join<Declaration, Entreprise> joinEntreprise = root.join("entreprise");
            return cb.equal(joinEntreprise.get("siret"), siret);
        };
    }
}
