package org.example.atlasrh.service;


import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.Date;

@Service
public class JwtService {

    private static final String TOKEN_TYPE_CLAIM = "type";
    private static final String ACCESS_TOKEN_TYPE = "access";
    private static final String REFRESH_TOKEN_TYPE = "refresh";
    private static final long REFRESH_TOKEN_DURATION_MS = 1000 * 60 * 60 * 24 * 7;
    private final String secretKey;
    private final long accessTokenDurationMs;
    private final Clock clock;
    private final ConcurrentMap<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public JwtService(
            @Value("${jwt.secret:${JWT_SECRET:}}") String secretKey,
            @Value("${jwt.access-expiration-ms:${JWT_EXPIRATION_MS:3600000}}") long accessTokenDurationMs) {
        this(secretKey, accessTokenDurationMs, Clock.systemUTC());
    }

    JwtService(String secretKey, long accessTokenDurationMs, Clock clock) {
        if (secretKey == null || secretKey.isBlank() || secretKey.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("jwt.secret must be at least 32 characters");
        }
        this.secretKey = secretKey;
        this.accessTokenDurationMs = accessTokenDurationMs;
        this.clock = clock;
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secretKey.getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserDetails userDetails) {
        return generateToken(userDetails, ACCESS_TOKEN_TYPE, accessTokenDurationMs);
    }

    public String generateRefreshToken(UserDetails userDetails) {
        return generateToken(userDetails, REFRESH_TOKEN_TYPE, REFRESH_TOKEN_DURATION_MS);
    }

    private String generateToken(
            UserDetails userDetails,
            String tokenType,
            long durationMs
    ) {
        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim(TOKEN_TYPE_CLAIM, tokenType)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(clock.instant()))
                .expiration(new Date(
                        clock.millis() + durationMs
                ))
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token){
        return parser()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public boolean isTokenValid(
            String token,
            UserDetails userDetails
    ){
        return isTokenValid(token, userDetails, ACCESS_TOKEN_TYPE);
    }

    public boolean isRefreshTokenValid(
            String token,
            UserDetails userDetails
    ) {
        return isTokenValid(token, userDetails, REFRESH_TOKEN_TYPE);
    }

    private boolean isTokenValid(
            String token,
            UserDetails userDetails,
            String expectedType
    ) {
        try {
            return extractUsername(token).equals(userDetails.getUsername())
                    && expectedType.equals(extractTokenType(token))
                    && !isTokenExpired(token)
                    && !isRevoked(token);
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private String extractTokenType(String token) {
        return parser()
                .parseSignedClaims(token)
                .getPayload()
                .get(TOKEN_TYPE_CLAIM, String.class);
    }

    private boolean isTokenExpired(String token){
        return extractExpiration(token).toInstant().isBefore(clock.instant());
    }

    private Date extractExpiration(String token){
        return parser()
                .parseSignedClaims(token)
                .getPayload()
                .getExpiration();
    }

    public void revoke(String token) {
        revokedTokens.put(
                extractTokenId(token),
                extractExpiration(token).toInstant()
        );
    }

    public boolean isRevoked(String token) {
        Instant expiration = revokedTokens.get(extractTokenId(token));
        if (expiration != null && expiration.isBefore(clock.instant())) {
            revokedTokens.remove(extractTokenId(token));
            return false;
        }
        return expiration != null;
    }

    private String extractTokenId(String token) {
        return parser()
                .parseSignedClaims(token)
                .getPayload()
                .getId();
    }

    private JwtParser parser() {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .clock(() -> Date.from(clock.instant()))
                .build();
    }
}
