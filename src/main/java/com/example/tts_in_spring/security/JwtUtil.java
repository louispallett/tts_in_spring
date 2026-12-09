package com.example.tts_in_spring.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
@Component
public class JwtUtil {
    private static final String TOKEN_VERSION_CLAIM = "ver";

    private final PrivateKey privateKey;
    private final PublicKey publicKey;
    @Getter
    private final long expiration;

    /**
     * The private key comes from jwt.private-key (the PEM text itself, e.g. from a hosting
     * provider's environment variable) or, if that is empty, from the file at jwt.private-key-path.
     * The public key is worked out from the private key.
     */
    public JwtUtil(
            @Value("${jwt.private-key:}") String privateKeyPem,
            @Value("${jwt.private-key-path:}") String privateKeyPath,
            @Value("${jwt.expiration}") long expiration,
            ResourceLoader resourceLoader
    ) throws IOException, NoSuchAlgorithmException, InvalidKeySpecException {
        String pem;
        if (!privateKeyPem.isBlank()) {
            pem = privateKeyPem;
        } else if (!privateKeyPath.isBlank()) {
            try (InputStream is = resourceLoader.getResource(privateKeyPath).getInputStream()) {
                pem = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            }
        } else {
            throw new IllegalStateException(
                    "No JWT signing key: set PRIVATE_KEY to the key itself, or PRIVATE_KEY_PATH to its file");
        }

        this.privateKey = parsePrivateKey(pem);
        this.publicKey = derivePublicKey(this.privateKey);
        this.expiration = expiration;
    }

    public String generateToken(Long userId, int tokenVersion) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim(TOKEN_VERSION_CLAIM, tokenVersion)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
    }

    public Long extractUserId(String token) {
        return Long.valueOf(getClaims(token).getSubject());
    }

    /** Null for tokens issued before versions were added. */
    public Integer extractTokenVersion(String token) {
        return getClaims(token).get(TOKEN_VERSION_CLAIM, Integer.class);
    }

    public boolean validateToken(String token) {
        try {
            Claims claims = getClaims(token);
            return !claims.getExpiration().before(new Date());
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Exposed so a controller can serve the public key / build a JWKS response. */
    public PublicKey getPublicKey() {
        return publicKey;
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(publicKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private static PrivateKey parsePrivateKey(String pem)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        String base64 = pem
                .replace("\\n", "") // in case the line breaks were pasted as literal "\n"
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(base64);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static PublicKey derivePublicKey(PrivateKey privateKey)
            throws NoSuchAlgorithmException, InvalidKeySpecException {
        RSAPrivateCrtKey key = (RSAPrivateCrtKey) privateKey;
        RSAPublicKeySpec spec = new RSAPublicKeySpec(key.getModulus(), key.getPublicExponent());
        return KeyFactory.getInstance("RSA").generatePublic(spec);
    }
}
