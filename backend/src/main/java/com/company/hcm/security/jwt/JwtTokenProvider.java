package com.company.hcm.security.jwt;

import com.company.hcm.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Component
public class JwtTokenProvider {

    private final AppProperties appProperties;
    private volatile SecretKey cachedKey;

    public JwtTokenProvider(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    private SecretKey getSigningKey() {
        if (cachedKey != null) {
            return cachedKey;
        }
        String rawSecret = appProperties.getJwt().getSecret();
        if (!StringUtils.hasText(rawSecret)) {
            throw new IllegalStateException("JWT_SECRET environment variable must be configured.");
        }
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(rawSecret);
            if (keyBytes.length < 32) {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(rawSecret.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ex) {
            try {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(rawSecret.getBytes(StandardCharsets.UTF_8));
            } catch (Exception shaEx) {
                throw new IllegalStateException("Failed to derive HMAC key", shaEx);
            }
        }
        cachedKey = Keys.hmacShaKeyFor(keyBytes);
        return cachedKey;
    }

    public String generateAccessToken(String userId, String email, Collection<String> roles) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + appProperties.getJwt().getAccessTokenExpirationMs());

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(email)
                .issuer(appProperties.getJwt().getIssuer())
                .audience().add(appProperties.getJwt().getAudience()).and()
                .claim("uid", userId)
                .claim("roles", new ArrayList<>(roles))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey(), Jwts.SIG.HS256)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .requireIssuer(appProperties.getJwt().getIssuer())
                .requireAudience(appProperties.getJwt().getAudience())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean validateToken(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        try {
            parseAndValidate(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public String getEmail(String token) {
        return parseAndValidate(token).getSubject();
    }

    public String getUserId(String token) {
        return parseAndValidate(token).get("uid", String.class);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRoles(String token) {
        Object raw = parseAndValidate(token).get("roles");
        if (raw instanceof List<?> list) {
            return list.stream().map(String::valueOf).toList();
        }
        return Collections.emptyList();
    }
}
