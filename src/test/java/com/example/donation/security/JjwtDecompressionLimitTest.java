package com.example.donation.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.CompressionException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.CompressionAlgorithm;
import java.security.KeyPair;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Garante que o jjwt em uso limita a descompressão (CVE-2026-142242), ver libs/README.md. */
class JjwtDecompressionLimitTest {

    private static final KeyPair PAIR = Jwts.SIG.RS256.keyPair().build();

    static Stream<CompressionAlgorithm> algorithms() {
        return Stream.of(Jwts.ZIP.DEF, Jwts.ZIP.GZIP);
    }

    @ParameterizedTest
    @MethodSource("algorithms")
    void rejectsJweDecompressionBomb(CompressionAlgorithm alg) {
        // Basta a chave pública do destinatário para criar este token.
        String jwe =
                Jwts.builder()
                        .content(new byte[8 * 1024 * 1024])
                        .compressWith(alg)
                        .encryptWith(PAIR.getPublic(), Jwts.KEY.RSA_OAEP_256, Jwts.ENC.A128GCM)
                        .compact();
        var parser = Jwts.parser().decryptWith(PAIR.getPrivate()).build();

        assertThatThrownBy(() -> parser.parseEncryptedContent(jwe))
                .isInstanceOf(CompressionException.class);
    }
}
