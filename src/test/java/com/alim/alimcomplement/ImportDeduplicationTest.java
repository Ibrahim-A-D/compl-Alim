package com.alim.alimcomplement;

import com.alim.alimcomplement.dto.ImportResult;
import com.alim.alimcomplement.entity.Declaration;
import com.alim.alimcomplement.repository.DeclarationRepository;
import com.alim.alimcomplement.service.ImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class ImportDeduplicationTest {

    @Autowired
    private ImportService importService;

    @Autowired
    private DeclarationRepository declarationRepository;

    @Test
    void deduplication_plantes_et_substances() throws Exception {
        var csv = new ClassPathResource("test-import-dedup.csv");
        ImportResult result = importService.importerCsv(csv.getInputStream());

        assertThat(result.importees()).isEqualTo(1);
        assertThat(result.ignorees()).isEqualTo(0);

        Declaration d = declarationRepository.findById(1L).orElseThrow();

        // Plantes : 2 entrées Ginkgo biloba Feuille identiques (doublon strict) → réduites à 1
        //           + 1 entrée Ginkgo biloba Feuille avec préparation différente (Poudre) → conservée
        // Total : 2 lignes
        assertThat(d.getPlantes()).hasSize(2);
        assertThat(d.getPlantes())
                .extracting(dp -> dp.getPreparation())
                .containsExactlyInAnyOrder("Extrait sec", "Poudre");

        // Substances : 2 entrées Vitamine C 80mg identiques (doublon strict) → réduites à 1
        //              + 1 entrée Vitamine C 40mg (quantité différente) → conservée
        // Total : 2 lignes
        assertThat(d.getSubstances()).hasSize(2);
        assertThat(d.getSubstances())
                .extracting(ds -> ds.getQuantiteParDjr().toPlainString())
                .containsExactlyInAnyOrder("80", "40");
    }

    @Test
    void import_idempotent() throws Exception {
        var csv = new ClassPathResource("test-import-dedup.csv");
        importService.importerCsv(csv.getInputStream());

        // Deuxième import : la déclaration existe déjà, elle est ignorée
        var csv2 = new ClassPathResource("test-import-dedup.csv");
        ImportResult result2 = importService.importerCsv(csv2.getInputStream());

        assertThat(result2.importees()).isEqualTo(0);
        assertThat(result2.ignorees()).isEqualTo(1);
    }
}
