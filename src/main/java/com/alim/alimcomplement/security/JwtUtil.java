package com.alim.alimcomplement.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Base64;
import java.util.Date;

// Utilitaire JWT : genere, valide et lit les tokens
@Component
public class JwtUtil {

    // Cle secrete pour signer les tokens
    private final SecretKey key;
    // Duree de validite en millisecondes
    private final long expiration;

    public JwtUtil(@Value("${app.jwt.secret}") String secret,
                   @Value("${app.jwt.expiration}") long expiration) {
        // Decode la cle base64 depuis application.properties
        this.key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
        this.expiration = expiration;
    }

    // Genere un token JWT contenant le username et une date d'expiration
    public String generateToken(String username) {
        Date now = new Date();
        return Jwts.builder()
                .subject(username)                              // Stocke le username
                .issuedAt(now)                                  // Date de creation
                .expiration(new Date(now.getTime() + expiration)) // Date d'expiration
                .signWith(key)                                  // Signe avec la cle secrete
                .compact();
    }

    // Extrait le username depuis un token valide
    public String extractUsername(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    // Verifie si le token est valide (signature correcte + non expire)
    public boolean isValid(String token) {
        try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            return false; // Token invalide ou expire
        }
    }
}
