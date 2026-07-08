package com.donation;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Teste de integração que sobe um PostgreSQL real via Testcontainers e valida
 * que todas as migrations Flyway aplicam com sucesso (o H2 dos testes unitários
 * não executa a sintaxe específica de Postgres das migrations).
 */
@SpringBootTest(properties = {
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.datasource.driver-class-name=org.postgresql.Driver"
})
@Testcontainers
class FlywayMigrationIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17.4-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void aplicaTodasAsMigrationsComSucesso() {
        Integer migrationsAplicadas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = true",
                Integer.class);

        assertThat(migrationsAplicadas).isGreaterThanOrEqualTo(7);
    }

    @Test
    void criaTabelasDoDominio() {
        Integer tabelas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = 'public' AND table_name IN "
                        + "('users', 'itens_solicitados', 'pontos_arrecadacao', 'doacoes', 'password_reset_tokens')",
                Integer.class);

        assertThat(tabelas).isEqualTo(5);
    }
}
