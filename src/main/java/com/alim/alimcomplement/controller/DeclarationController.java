package com.alim.alimcomplement.controller;
import com.alim.alimcomplement.dto.DeclarationDto;
import com.alim.alimcomplement.entity.Declaration;
import com.alim.alimcomplement.repository.AdditifRepository;
import com.alim.alimcomplement.repository.DeclarationRepository;
import com.alim.alimcomplement.repository.PlanteRepository;
import com.alim.alimcomplement.spec.DeclarationSpecs;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@Transactional(readOnly = true)
@RequestMapping("/api")
public class DeclarationController {

    private final DeclarationRepository declarationRepository;
    private final PlanteRepository planteRepository;
    private final AdditifRepository additifRepository;

    public DeclarationController(DeclarationRepository declarationRepository,
                                 PlanteRepository planteRepository,
                                 AdditifRepository additifRepository) {
        this.declarationRepository = declarationRepository;
        this.planteRepository = planteRepository;
        this.additifRepository = additifRepository;
    }

    @GetMapping("/declarations")
    public Page<DeclarationDto> search(
            @RequestParam(required = false) String nom,
            @RequestParam(required = false) String decision,
            @RequestParam(required = false) String article,
            @RequestParam(required = false) String forme,
            @RequestParam(required = false) String plante,
            @RequestParam(required = false) String additif,
            @RequestParam(required = false) String siret,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Specification<Declaration> spec = (root, query, cb) -> cb.conjunction();

        if (nom != null && !nom.isBlank()) spec = spec.and(DeclarationSpecs.nomContient(nom));
        if (decision != null && !decision.isBlank()) spec = spec.and(DeclarationSpecs.decisionEgale(decision));
        if (article != null && !article.isBlank()) spec = spec.and(DeclarationSpecs.articleEgale(article));
        if (forme != null && !forme.isBlank()) spec = spec.and(DeclarationSpecs.formeGaleniqueEgale(forme));
        if (plante != null && !plante.isBlank()) spec = spec.and(DeclarationSpecs.contientPlante(plante));
        if (additif != null && !additif.isBlank()) spec = spec.and(DeclarationSpecs.contientAdditif(additif));
        if (siret != null && !siret.isBlank()) spec = spec.and(DeclarationSpecs.siretEgale(siret));

        return declarationRepository.findAll(spec, PageRequest.of(page, size))
                .map(DeclarationDto::from);
    }

    @GetMapping("/declarations/{id}")
    public ResponseEntity<DeclarationDto> getById(@PathVariable Long id) {
        return declarationRepository.findById(id)
                .map(DeclarationDto::from)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/plantes")
    public Page<?> getPlantes(@RequestParam(defaultValue = "0") int page,
                              @RequestParam(defaultValue = "20") int size) {
        return planteRepository.findAll(org.springframework.data.domain.PageRequest.of(page, size));
    }

    @GetMapping("/additifs")
    public Page<?> getAdditifs(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "20") int size) {
        return additifRepository.findAll(org.springframework.data.domain.PageRequest.of(page, size));
    }
}
