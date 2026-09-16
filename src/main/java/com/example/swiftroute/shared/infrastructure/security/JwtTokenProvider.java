package com.example.swiftroute.shared.infrastructure.security;

import com.example.swiftroute.shared.domain.Role;
import com.example.swiftroute.shared.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {
    private final SecretKey secretKey;
    private final long expiration;

    public JwtTokenProvider(
            @Value("${swiftroute.jwt.secret}") String secret,
            @Value("${swiftroute.jwt.expiration}") long expiration) {

        this.secretKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );

        this.expiration = expiration;
    }

    public String generateToken(User user) {
        Date now  = new Date();

        Date expirationDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(user.getUsername())
                .claim("id", user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(now)
                .expiration(expirationDate)
                .signWith(secretKey)
                .compact();
    }

    public String extractEmail(String token) {

        Claims claims = extractAllClaims(token);

        return claims.getSubject();
    }

    public UUID extractUserId(String token) {

        Claims claims = extractAllClaims(token);

        String userId = claims.get("id", String.class);

        return UUID.fromString(userId);
    }

    public Role extractRole(String token) {

        Claims claims = extractAllClaims(token);

        String role = claims.get("role", String.class);

        return Role.valueOf(role);
    }

    public boolean validateToken(String token) {

        try {
            extractAllClaims(token);

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

}
