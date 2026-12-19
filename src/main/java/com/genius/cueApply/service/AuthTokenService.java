package com.genius.cueApply.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class AuthTokenService {
    private final SecretKey signingKey;
    private final long expirationMs;

    public AuthTokenService(
            @Value("${cueapply.jwt.secret}") String secret,
            @Value("${cueapply.jwt.expiration-ms}") long expirationMs
    ){
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if(keyBytes.length < 32){
            throw new IllegalArgumentException("cueapply.jwt.secret must be at least 32 characters");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    public String generateToken(String email,String candidateId){
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email.toLowerCase())
                .claim("candidateId", candidateId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey)
                .compact();
    }

    public Claims parseAndValidate(String token){
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token){
        return parseAndValidate(token).getSubject();
    }

    public String extractCandidateId(String token){
        return parseAndValidate(token).get("candidateId", String.class);
    }

}