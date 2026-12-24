package com.example.donation.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.CompressionAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;
    private static final String SECRET = "test-secret-key-that-is-long-enough-for-hmac-sha256";

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "secretKeyString", SECRET);
        ReflectionTestUtils.setField(provider, "validityInMilliseconds", 3600000L);
        provider.init();
    }

    @Test
    void createToken_returnsNonBlankJwt() {
        assertThat(provider.createToken(authFor("alice@example.com"))).isNotBlank();
    }

    @Test
    void getUsername_extractsSubjectFromToken() {
        String token = provider.createToken(authFor("alice@example.com"));
        assertThat(provider.getUsername(token)).isEqualTo("alice@example.com");
    }

    @Test
    void validateToken_trueForValidToken() {
        String token = provider.createToken(authFor("alice@example.com"));
        assertThat(provider.validateToken(token)).isTrue();
    }

    @Test
    void validateToken_falseForGarbage() {
        assertThat(provider.validateToken("not.a.token")).isFalse();
    }

    @Test
    void validateToken_falseForTamperedToken() {
        String token = provider.createToken(authFor("alice@example.com")) + "tampered";
        assertThat(provider.validateToken(token)).isFalse();
    }

    @Test
    void rejectsSignedTokenCompressedWithDeflate() {
        assertRejectsCompressedJws(Jwts.ZIP.DEF);
    }

    @Test
    void rejectsSignedTokenCompressedWithGzip() {
        assertRejectsCompressedJws(Jwts.ZIP.GZIP);
    }

    @Test
    void rejectsCompressedJweEncryptedWithSameKey() {
        // 64 bytes: tamanho exigido por A256CBC-HS512 com chave direta (alg=dir)
        String secret = "0123456789abcdef".repeat(4);
        ReflectionTestUtils.setField(provider, "secretKeyString", secret);
        provider.init();
        SecretKey key = keyFor(secret);
        String jwe =
                Jwts.builder()
                        .subject("alice@example.com")
                        .compressWith(Jwts.ZIP.DEF)
                        .encryptWith(key, Jwts.KEY.DIRECT, Jwts.ENC.A256CBC_HS512)
                        .compact();

        // garante que o token e valido e so e recusado pela configuracao do provider
        assertThat(
                        Jwts.parser()
                                .decryptWith(key)
                                .build()
                                .parseEncryptedClaims(jwe)
                                .getPayload()
                                .getSubject())
                .isEqualTo("alice@example.com");
        assertThat(provider.validateToken(jwe)).isFalse();
        assertThatThrownBy(() -> provider.getUsername(jwe))
                .isInstanceOf(UnsupportedJwtException.class)
                .hasMessageContaining("decryption is disabled");
    }

    private void assertRejectsCompressedJws(CompressionAlgorithm zip) {
        String token =
                Jwts.builder()
                        .subject("alice@example.com")
                        .compressWith(zip)
                        .signWith(keyFor(SECRET))
                        .compact();

        assertThat(provider.validateToken(token)).isFalse();
        assertThatThrownBy(() -> provider.getUsername(token))
                .isInstanceOf(UnsupportedJwtException.class);
    }

    private SecretKey keyFor(String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    private Authentication authFor(String email) {
        var user =
                new User(
                        email,
                        "pass",
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_DOADOR")));
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}
