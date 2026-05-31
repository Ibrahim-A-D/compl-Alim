package com.alim.alimcomplement.controller;

import com.alim.alimcomplement.dto.ImportResult;
import com.alim.alimcomplement.service.ImportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Controleur d'import CSV
// Endpoint protege par JWT (configure dans SecurityConfig)
@RestController
@RequestMapping("/api")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    // POST /api/import : recoit un fichier CSV et importe les declarations en base
    // Necessite un token JWT valide
    @PostMapping("/import")
    public ResponseEntity<ImportResult> importCsv(@RequestParam("file") MultipartFile file) throws Exception {
        // Verifie que le fichier n'est pas vide
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        // Lance l'import et retourne le nombre de lignes importees/ignorees
        ImportResult result = importService.importerCsv(file.getInputStream());
        return ResponseEntity.ok(result);
    }
}
