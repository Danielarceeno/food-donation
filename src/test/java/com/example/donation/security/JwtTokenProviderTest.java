package com.example.donation.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Collections;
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

    private Authentication authFor(String email) {
        var user =
                new User(
                        email,
                        "pass",
                        Collections.singletonList(new SimpleGrantedAuthority("ROLE_DOADOR")));
        return new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
    }
}
