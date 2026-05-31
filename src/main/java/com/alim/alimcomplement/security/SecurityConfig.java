package com.alim.alimcomplement.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// Configuration Spring Security :
// - API stateless (pas de session serveur)
// - Stats et import proteges par JWT
// - Recherche et referentiels publics
// - CORS pour le frontend
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Active CORS
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // Desactive CSRF (inutile en stateless)
            .csrf(csrf -> csrf.disable())
            // Pas de session : chaque requete doit avoir son token
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // Regles d'acces aux endpoints
            .authorizeHttpRequests(auth -> auth
                // Publics : login, recherche, referentiels, swagger
                .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/declarations/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/plantes").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/additifs").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                // Proteges : stats et import (token JWT obligatoire)
                .requestMatchers(HttpMethod.GET, "/api/stats/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/import").authenticated()
                // Tout le reste est public par defaut
                .anyRequest().permitAll()
            )
            // Insere notre filtre JWT avant le filtre d'auth par defaut
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // Configuration CORS : autorise le frontend a appeler l'API
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("*"));          // Toutes les origines
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        config.setAllowedHeaders(List.of("*"));          // Tous les headers (dont Authorization)
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
