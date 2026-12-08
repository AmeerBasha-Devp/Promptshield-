package com.promptshield.security;

import com.promptshield.config.JwtProperties;
import com.promptshield.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Creates and verifies JWTs (HS256). The signing key is read from the JWT_SECRET environment variable.
 */
@Service
public class JwtService {

    private static final String ISSUER = "promptshield";

    private final SecretKey key;
    private final Duration ttl;

    public JwtService(JwtProperties props) {
        byte[] bytes;
        try {
            bytes = Decoders.BASE64.decode(props.secret());
        } catch (RuntimeException e) {
            throw new IllegalStateException("JWT_SECRET must be a valid Base64 string");
        }
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes (256 bits)");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttl = Duration.ofMinutes(props.expirationMinutes());
    }

    public String generateToken(User user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .id(UUID.randomUUID().toString())      // jti: lets us revoke this exact token on logout
                .issuer(ISSUER)
                .subject(user.getEmail())
                .claim("uid", user.getId().toString())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    /** Verifies signature, expiry and issuer. Throws io.jsonwebtoken.JwtException if anything is wrong. */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(ISSUER)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationSeconds() {
        return ttl.toSeconds();
    }
}
