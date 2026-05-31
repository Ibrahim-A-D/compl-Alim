package com.alim.alimcomplement.service;

import com.alim.alimcomplement.dto.ImportResult;
import com.alim.alimcomplement.dto.PlanteDto;
import com.alim.alimcomplement.dto.SubstanceDto;
import com.alim.alimcomplement.entity.*;
import com.alim.alimcomplement.repository.*;
import com.fasterxml.jackson.core.json.JsonReadFeature;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

// Service d'import CSV
// Lit un fichier CSV de declarations de complements alimentaires
// et les enregistre en base avec toutes leurs relations
@Service
public class ImportService {

    private static final Logger log = LoggerFactory.getLogger(ImportService.class);
    // Nombre de lignes traitees par transaction (pour la performance)
    private static final int BATCH_SIZE = 500;

    // Repositories pour chaque entite
    private final DeclarationRepository declarationRepository;
    private final EntrepriseRepository entrepriseRepository;
    private final MarqueRepository marqueRepository;
    private final PlanteRepository planteRepository;
    private final SubstanceRepository substanceRepository;
    private final AdditifRepository additifRepository;
    private final PopulationCibleRepository populationCibleRepository;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    // Pour parser les champs JSON dans le CSV (plantes, substances, additifs)
    private final ObjectMapper objectMapper;

    public ImportService(DeclarationRepository declarationRepository,
                         EntrepriseRepository entrepriseRepository,
                         MarqueRepository marqueRepository,
                         PlanteRepository planteRepository,
                         SubstanceRepository substanceRepository,
                         AdditifRepository additifRepository,
                         PopulationCibleRepository populationCibleRepository,
                         EntityManager entityManager,
                         PlatformTransactionManager transactionManager) {
        this.declarationRepository = declarationRepository;
        this.entrepriseRepository = entrepriseRepository;
        this.marqueRepository = marqueRepository;
        this.planteRepository = planteRepository;
        this.substanceRepository = substanceRepository;
        this.additifRepository = additifRepository;
        this.populationCibleRepository = populationCibleRepository;
        this.entityManager = entityManager;
        this.transactionTemplate = new TransactionTemplate(transactionManager);

        // Config du mapper JSON : tolere les quotes simples et ignore les champs inconnus
        this.objectMapper = JsonMapper.builder()
                .enable(JsonReadFeature.ALLOW_SINGLE_QUOTES)
                .enable(JsonReadFeature.ALLOW_UNQUOTED_FIELD_NAMES)
                .build()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    // Methode principale : lit le CSV et importe les declarations en base
    // Retourne le nombre de lignes importees et ignorees
    public ImportResult importerCsv(InputStream inputStream) throws Exception {
        // Configure le lecteur CSV (separateur point-virgule, encodage UTF-8)
        var csvParser = new CSVParserBuilder().withSeparator(';').build();
        var reader = new CSVReaderBuilder(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                .withCSVParser(csvParser)
                .build();

        // Lit la premiere ligne pour connaitre les noms de colonnes
        String[] headers = reader.readNext();
        if (headers == null) {
            throw new IllegalArgumentException("Fichier CSV vide");
        }
        // Supprime le BOM UTF-8 si present
        headers[0] = headers[0].replace("\uFEFF", "");

        // Mappe chaque nom de colonne a son index
        Map<String, Integer> headerIndex = new HashMap<>();
        for (int i = 0; i < headers.length; i++) {
            headerIndex.put(headers[i].trim(), i);
        }

        // Caches pour eviter de recreer les entites deja existantes en base
        Map<String, Entreprise> cacheEntreprise = new HashMap<>();
        Map<String, Marque> cacheMarque = new HashMap<>();
        Map<String, Plante> cachePlante = new HashMap<>();
        Map<String, Substance> cacheSubstance = new HashMap<>();
        Map<String, Additif> cacheAdditif = new HashMap<>();
        Map<String, PopulationCible> cachePopulation = new HashMap<>();

        int importees = 0;
        int ignorees = 0;
        int totalLues = 0;

        List<String[]> batch = new ArrayList<>(BATCH_SIZE);

        // Lecture ligne par ligne, traitement par batch de 500
        String[] line;
        while ((line = reader.readNext()) != null) {
            batch.add(line);
            totalLues++;

            // Quand le batch est plein, on le traite en une transaction
            if (batch.size() >= BATCH_SIZE) {
                int[] result = processBatch(batch, headerIndex,
                        cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
                importees += result[0];
                ignorees += result[1];
                batch.clear();
                log.info("Progression : {} lignes lues, {} importées, {} ignorées", totalLues, importees, ignorees);
            }
        }

        // Traite le dernier batch (incomplet)
        if (!batch.isEmpty()) {
            int[] result = processBatch(batch, headerIndex,
                    cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
            importees += result[0];
            ignorees += result[1];
        }

        reader.close();
        log.info("Import terminé : {} lignes lues, {} importées, {} ignorées", totalLues, importees, ignorees);

        return new ImportResult(importees, ignorees);
    }

    // Traite un batch dans une seule transaction
    // Si le batch echoue, retente ligne par ligne
    private int[] processBatch(List<String[]> lines, Map<String, Integer> headerIndex,
                               Map<String, Entreprise> cacheEntreprise,
                               Map<String, Marque> cacheMarque,
                               Map<String, Plante> cachePlante,
                               Map<String, Substance> cacheSubstance,
                               Map<String, Additif> cacheAdditif,
                               Map<String, PopulationCible> cachePopulation) {

        try {
            return transactionTemplate.execute(status -> {
                int imp = 0;
                int ign = 0;

                for (String[] line : lines) {
                    boolean imported = processLineSafe(line, headerIndex,
                            cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
                    if (imported) imp++;
                    else ign++;
                }

                // Envoie les INSERT en base et vide le cache Hibernate
                entityManager.flush();
                entityManager.clear();
                clearCaches(cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);

                return new int[]{imp, ign};
            });
        } catch (Exception e) {
            // Batch echoue : on retente chaque ligne individuellement
            log.warn("Batch échoué ({}), retry ligne par ligne", e.getMessage());
            clearCaches(cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
            return processLineByLine(lines, headerIndex,
                    cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
        }
    }

    // Mode fallback : traite chaque ligne dans sa propre transaction
    private int[] processLineByLine(List<String[]> lines, Map<String, Integer> headerIndex,
                                    Map<String, Entreprise> cacheEntreprise,
                                    Map<String, Marque> cacheMarque,
                                    Map<String, Plante> cachePlante,
                                    Map<String, Substance> cacheSubstance,
                                    Map<String, Additif> cacheAdditif,
                                    Map<String, PopulationCible> cachePopulation) {
        int imp = 0;
        int ign = 0;

        for (String[] line : lines) {
            try {
                Boolean result = transactionTemplate.execute(status -> {
                    boolean imported = processLineSafe(line, headerIndex,
                            cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
                    entityManager.flush();
                    entityManager.clear();
                    clearCaches(cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
                    return imported;
                });
                if (Boolean.TRUE.equals(result)) imp++;
                else ign++;
            } catch (Exception e) {
                log.warn("Ligne ignorée après erreur : {}", e.getMessage());
                clearCaches(cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
                ign++;
            }
        }

        return new int[]{imp, ign};
    }

    // Wrapper qui convertit les exceptions checked en RuntimeException
    private boolean processLineSafe(String[] line, Map<String, Integer> headerIndex,
                                    Map<String, Entreprise> cacheEntreprise,
                                    Map<String, Marque> cacheMarque,
                                    Map<String, Plante> cachePlante,
                                    Map<String, Substance> cacheSubstance,
                                    Map<String, Additif> cacheAdditif,
                                    Map<String, PopulationCible> cachePopulation) {
        try {
            return processLine(line, headerIndex,
                    cacheEntreprise, cacheMarque, cachePlante, cacheSubstance, cacheAdditif, cachePopulation);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Vide tous les caches (necessaire apres flush/clear de l'EntityManager)
    private void clearCaches(Map<String, Entreprise> cacheEntreprise,
                             Map<String, Marque> cacheMarque,
                             Map<String, Plante> cachePlante,
                             Map<String, Substance> cacheSubstance,
                             Map<String, Additif> cacheAdditif,
                             Map<String, PopulationCible> cachePopulation) {
        cacheEntreprise.clear();
        cacheMarque.clear();
        cachePlante.clear();
        cacheSubstance.clear();
        cacheAdditif.clear();
        cachePopulation.clear();
    }

    // Traite une ligne CSV : cree la declaration et toutes ses relations
    // Retourne true si importee, false si ignoree (doublon ou id manquant)
    private boolean processLine(String[] line, Map<String, Integer> headerIndex,
                                Map<String, Entreprise> cacheEntreprise,
                                Map<String, Marque> cacheMarque,
                                Map<String, Plante> cachePlante,
                                Map<String, Substance> cacheSubstance,
                                Map<String, Additif> cacheAdditif,
                                Map<String, PopulationCible> cachePopulation) throws Exception {

        // Recupere l'id de la declaration
        String idStr = getCell(line, headerIndex, "id");
        if (idStr == null || idStr.isBlank()) return false;

        Long id = Long.parseLong(idStr.trim());

        // Ignore si la declaration existe deja en base (pas de doublon)
        if (declarationRepository.existsById(id)) return false;

        // Cree la declaration avec les champs simples du CSV
        Declaration declaration = new Declaration();
        declaration.setId(id);
        declaration.setNumeroDeclarationTeleicare(getCell(line, headerIndex, "numero_declaration_teleicare"));
        declaration.setArticleProcedure(getCell(line, headerIndex, "article_procedure"));
        declaration.setDecision(getCell(line, headerIndex, "decision"));
        declaration.setNomCommercial(getCell(line, headerIndex, "nom_commercial"));
        declaration.setGamme(getCell(line, headerIndex, "gamme"));
        declaration.setFormeGalenique(getCell(line, headerIndex, "forme_galenique"));
        declaration.setDoseJournaliere(getCell(line, headerIndex, "dose_journaliere"));
        declaration.setModeEmploi(getCell(line, headerIndex, "mode_emploi"));
        declaration.setMisesEnGarde(getCell(line, headerIndex, "mises_en_garde"));
        declaration.setObjectifEffet(getCell(line, headerIndex, "objectif_effet"));
        declaration.setAromes(getCell(line, headerIndex, "aromes"));

        // Parse les dates
        String dateDecisionStr = getCell(line, headerIndex, "date_decision");
        if (dateDecisionStr != null && !dateDecisionStr.isBlank()) {
            declaration.setDateDecision(parseOffsetDateTime(dateDecisionStr));
        }
        String dateRetraitStr = getCell(line, headerIndex, "date_retrait");
        if (dateRetraitStr != null && !dateRetraitStr.isBlank()) {
            declaration.setDateRetrait(parseLocalDate(dateRetraitStr));
        }

        // --- Entreprise : cherche par SIRET ou par nom, cree si inexistante ---
        String nomEntreprise = getCell(line, headerIndex, "responsable_mise_sur_marche");
        String siret = getCell(line, headerIndex, "siret_responsable_mise_sur_marche");
        String vat = getCell(line, headerIndex, "vat_responsable_mise_sur_marche");
        String adresseRaw = getCell(line, headerIndex, "adresse_responsable_mise_sur_marche");

        if (nomEntreprise != null && !nomEntreprise.isBlank()) {
            String cacheKey = siret != null && !siret.isBlank() ? siret : nomEntreprise;
            Entreprise entreprise = cacheEntreprise.computeIfAbsent(cacheKey, k -> {
                if (siret != null && !siret.isBlank()) {
                    return entrepriseRepository.findBySiret(siret).orElseGet(() -> {
                        Entreprise e = new Entreprise();
                        e.setNom(nomEntreprise);
                        e.setSiret(siret);
                        e.setVat(vat);
                        parseAdresse(adresseRaw, e);
                        return entrepriseRepository.save(e);
                    });
                } else {
                    return entrepriseRepository.findFirstByNom(nomEntreprise).orElseGet(() -> {
                        Entreprise e = new Entreprise();
                        e.setNom(nomEntreprise);
                        e.setVat(vat);
                        parseAdresse(adresseRaw, e);
                        return entrepriseRepository.save(e);
                    });
                }
            });
            declaration.setEntreprise(entreprise);
        }

        // --- Marque : cherche par nom, cree si inexistante ---
        String marqueNom = getCell(line, headerIndex, "marque");
        if (marqueNom != null && !marqueNom.isBlank()) {
            Marque marque = cacheMarque.computeIfAbsent(marqueNom, k ->
                    marqueRepository.findByNom(k).orElseGet(() -> marqueRepository.save(new Marque(k)))
            );
            declaration.setMarque(marque);
        }

        // --- Plantes : parse le JSON, deduplique, cree les relations ---
        String plantesRaw = getCell(line, headerIndex, "plantes");
        if (plantesRaw != null && !plantesRaw.isBlank()) {
            List<PlanteDto> planteDtos = objectMapper.readValue(plantesRaw, new TypeReference<>() {});
            Set<String> seenPlantes = new HashSet<>();
            List<DeclarationPlante> dps = new ArrayList<>();
            for (PlanteDto dto : planteDtos) {
                if (dto.nom() == null || dto.nom().isBlank()) continue;
                // Cle de deduplication pour eviter les doublons dans la meme declaration
                String dedupeKey = nullSafe(dto.nom()) + "|" + nullSafe(dto.partie()) + "|"
                        + nullSafe(dto.preparation()) + "|" + nullSafe(dto.quantiteParDjr()) + "|" + nullSafe(dto.unite());
                if (!seenPlantes.add(dedupeKey)) continue;
                // Cherche ou cree la plante en base
                Plante plante = cachePlante.computeIfAbsent(dto.nom(), k ->
                        planteRepository.findByNomLatin(k).orElseGet(() -> planteRepository.save(new Plante(k)))
                );
                // Cree la relation declaration-plante
                DeclarationPlante dp = new DeclarationPlante();
                dp.setDeclaration(declaration);
                dp.setPlante(plante);
                dp.setPartie(dto.partie());
                dp.setPreparation(dto.preparation());
                dp.setQuantiteParDjr(parseBigDecimal(dto.quantiteParDjr()));
                dp.setUnite(dto.unite());
                dps.add(dp);
            }
            declaration.setPlantes(dps);
        }

        // --- Substances : parse le JSON, deduplique, cree les relations ---
        String substancesRaw = getCell(line, headerIndex, "substances");
        if (substancesRaw != null && !substancesRaw.isBlank()) {
            List<SubstanceDto> substanceDtos = objectMapper.readValue(substancesRaw, new TypeReference<>() {});
            Set<String> seenSubstances = new HashSet<>();
            List<DeclarationSubstance> dss = new ArrayList<>();
            for (SubstanceDto dto : substanceDtos) {
                if (dto.nom() == null || dto.nom().isBlank()) continue;
                String dedupeKey = nullSafe(dto.nom()) + "|" + nullSafe(dto.quantiteParDjr()) + "|" + nullSafe(dto.unite());
                if (!seenSubstances.add(dedupeKey)) continue;
                Substance substance = cacheSubstance.computeIfAbsent(dto.nom(), k ->
                        substanceRepository.findByNom(k).orElseGet(() -> substanceRepository.save(new Substance(k)))
                );
                DeclarationSubstance ds = new DeclarationSubstance();
                ds.setDeclaration(declaration);
                ds.setSubstance(substance);
                ds.setQuantiteParDjr(parseBigDecimal(dto.quantiteParDjr()));
                ds.setUnite(dto.unite());
                dss.add(ds);
            }
            declaration.setSubstances(dss);
        }

        // --- Additifs : parse la liste JSON de codes ---
        String additifsRaw = getCell(line, headerIndex, "additifs");
        if (additifsRaw != null && !additifsRaw.isBlank()) {
            List<String> codes = objectMapper.readValue(additifsRaw, new TypeReference<>() {});
            Set<Additif> additifs = new HashSet<>();
            for (String code : codes) {
                if (code == null || code.isBlank()) continue;
                String trimmed = code.trim();
                Additif additif = cacheAdditif.computeIfAbsent(trimmed, k ->
                        additifRepository.findByCode(k).orElseGet(() -> additifRepository.save(new Additif(k)))
                );
                additifs.add(additif);
            }
            declaration.setAdditifs(additifs);
        }

        // --- Populations cibles : parse la liste separee par virgules ---
        String populationsRaw = getCell(line, headerIndex, "populations_cibles");
        if (populationsRaw != null && !populationsRaw.isBlank()) {
            String[] pops = populationsRaw.split(",");
            Set<PopulationCible> populations = new HashSet<>();
            for (String pop : pops) {
                String trimmed = pop.trim();
                if (trimmed.isEmpty()) continue;
                PopulationCible pc = cachePopulation.computeIfAbsent(trimmed, k ->
                        populationCibleRepository.findByLibelle(k).orElseGet(() -> populationCibleRepository.save(new PopulationCible(k)))
                );
                populations.add(pc);
            }
            declaration.setPopulationsCibles(populations);
        }

        // Sauvegarde la declaration complete en base
        declarationRepository.save(declaration);
        return true;
    }

    // Recupere la valeur d'une cellule par nom de colonne
    // Retourne null si la colonne n'existe pas ou si la valeur est vide
    private String getCell(String[] line, Map<String, Integer> headerIndex, String column) {
        Integer idx = headerIndex.get(column);
        if (idx == null || idx >= line.length) return null;
        String val = line[idx];
        return val == null || val.isBlank() ? null : val.trim();
    }

    // Parse le champ JSON d'adresse pour extraire code postal et pays
    private void parseAdresse(String adresseRaw, Entreprise entreprise) {
        if (adresseRaw == null || adresseRaw.isBlank()) return;
        try {
            Map<String, String> adresse = objectMapper.readValue(adresseRaw, new TypeReference<>() {});
            entreprise.setCodePostal(adresse.get("code_postal"));
            entreprise.setPays(adresse.get("pays"));
        } catch (Exception ignored) {
        }
    }

    // Parse une date avec timezone (format ISO)
    private OffsetDateTime parseOffsetDateTime(String value) {
        try {
            return OffsetDateTime.parse(value, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        } catch (DateTimeParseException e) {
            try {
                return OffsetDateTime.parse(value);
            } catch (DateTimeParseException ex) {
                return null;
            }
        }
    }

    // Parse une date simple (format yyyy-MM-dd)
    private LocalDate parseLocalDate(String value) {
        try {
            return LocalDate.parse(value, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    // Parse un nombre decimal (gere la virgule francaise)
    private BigDecimal parseBigDecimal(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return new BigDecimal(value.replace(",", ".").trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Retourne chaine vide si null (pour les cles de deduplication)
    private String nullSafe(String value) {
        return value == null ? "" : value;
    }
}
