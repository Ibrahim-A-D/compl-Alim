package com.alim.alimcomplement.controller;

import com.alim.alimcomplement.dto.LoginRequest;
import com.alim.alimcomplement.dto.LoginResponse;
import com.alim.alimcomplement.security.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Controleur d'authentification
// Fournit un endpoint de login qui retourne un token JWT
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtUtil jwtUtil;
    // Identifiants admin definis dans application.properties (pas de table en base)
    private final String adminUsername;
    private final String adminPassword;

    public AuthController(JwtUtil jwtUtil,
                          @Value("${app.admin.username}") String adminUsername,
                          @Value("${app.admin.password}") String adminPassword) {
        this.jwtUtil = jwtUtil;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    // POST /api/auth/login : verifie les identifiants et retourne un token
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        // Compare avec les identifiants admin configures
        if (adminUsername.equals(request.username()) && adminPassword.equals(request.password())) {
            String token = jwtUtil.generateToken(request.username());
            return ResponseEntity.ok(new LoginResponse(token));
        }
        // Mauvais identifiants : erreur 401
        return ResponseEntity.status(401).body("Identifiants invalides");
    }
}
