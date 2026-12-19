package com.moviemate.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

/**
 * Self-contained HS256 JWT token utility using standard JDK cryptography.
 * Avoids external JWT library bloat while maintaining standard Base64URL JWT format.
 */
@Component
public class JwtService {

    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    private final byte[] secretBytes;
    private final long expirationHours;
    private final String cookieName;
    private final boolean cookieSecure;

    public JwtService(
            @Value("${moviemate.security.jwt-secret}") String secret,
            @Value("${moviemate.security.jwt-expiration-hours:24}") long expirationHours,
            @Value("${moviemate.security.cookie-name:mm_token}") String cookieName,
            @Value("${moviemate.security.cookie-secure:false}") boolean cookieSecure
    ) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expirationHours = expirationHours;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
    }

    public record JwtClaims(Long userId, String email, List<String> roles, Instant expiresAt) {
    }

    public String generateToken(Long userId, String email, Collection<String> roles) {
        Instant now = Instant.now();
        long iat = now.getEpochSecond();
        long exp = now.plus(Duration.ofHours(expirationHours)).getEpochSecond();

        String rolesCsv = String.join(",", roles);
        String payloadJson = "{\"sub\":\"" + userId
                + "\",\"email\":\"" + escapeJson(email)
                + "\",\"roles\":\"" + escapeJson(rolesCsv)
                + "\",\"iat\":" + iat
                + ",\"exp\":" + exp + "}";

        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = HEADER_B64 + "." + payloadB64;
        String sigB64 = sign(signingInput);
        return signingInput + "." + sigB64;
    }

    public Optional<JwtClaims> validateAndParse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }

            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            Long userId = Long.parseLong(extractJsonString(payload, "sub"));
            String email = extractJsonString(payload, "email");
            String rolesRaw = extractJsonString(payload, "roles");
            long exp = Long.parseLong(extractJsonNumber(payload, "exp"));
            Instant expiresAt = Instant.ofEpochSecond(exp);
            if (expiresAt.isBefore(Instant.now())) {
                return Optional.empty();
            }

            List<String> roles = rolesRaw.isBlank()
                    ? List.of()
                    : Arrays.stream(rolesRaw.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
            return Optional.of(new JwtClaims(userId, email, roles, expiresAt));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    public ResponseCookie buildAuthCookie(String token) {
        return ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofHours(expirationHours))
                .build();
    }

    public ResponseCookie buildLogoutCookie() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }

    public String getCookieName() {
        return cookieName;
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT token", ex);
        }
    }

    private static String escapeJson(String input) {
        return input.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        start += marker.length();
        StringBuilder sb = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\' && i + 1 < json.length()) {
                sb.append(json.charAt(++i));
            } else if (c == '"') {
                break;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String extractJsonNumber(String json, String key) {
        String marker = "\"" + key + "\":";
        int start = json.indexOf(marker);
        if (start < 0) return "0";
        start += marker.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) {
            end++;
        }
        return json.substring(start, end);
    }
}
