package com.alim.alimcomplement.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Filtre qui intercepte chaque requete pour verifier le token JWT
// S'execute une seule fois par requete (OncePerRequestFilter)
@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        // Recupere le header Authorization
        String header = request.getHeader("Authorization");

        // Si le header contient un Bearer token, on le valide
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7); // Enleve le prefixe "Bearer "

            if (jwtUtil.isValid(token)) {
                // Token valide : on authentifie l'utilisateur dans le contexte Spring Security
                String username = jwtUtil.extractUsername(token);
                var auth = new UsernamePasswordAuthenticationToken(username, null, List.of());
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }

        // Continue vers le prochain filtre (ou le controleur)
        filterChain.doFilter(request, response);
    }
}
