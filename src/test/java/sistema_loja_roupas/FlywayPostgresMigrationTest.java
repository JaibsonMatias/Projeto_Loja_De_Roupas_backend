package sistema_loja_roupas;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers(disabledWithoutDocker = true)
class FlywayPostgresMigrationTest {

    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void aplicaTodasAsMigracoesEmUmBancoNovo() throws Exception {
        String schema = "fresh_database";

        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .schemas(schema)
                .defaultSchema(schema)
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();

        assertTrue(tableExists(schema, "categorias"));
        assertTrue(tableExists(schema, "produtos"));
        assertTrue(tableExists(schema, "auditoria_operacoes"));
        assertEquals(List.of("1", "2"), appliedVersions(schema));
    }

    @Test
    void criaBaselineEAplicaSomenteMigracoesPosterioresEmSchemaExistente() throws Exception {
        String schema = "existing_database";

        try (Connection connection = connection();
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
            statement.execute("CREATE TABLE " + schema + ".categorias (id BIGINT PRIMARY KEY)");
        }

        Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration")
                .schemas(schema)
                .defaultSchema(schema)
                .baselineOnMigrate(true)
                .baselineVersion("1")
                .load()
                .migrate();

        assertTrue(tableExists(schema, "categorias"));
        assertTrue(tableExists(schema, "auditoria_operacoes"));
        assertFalse(tableExists(schema, "produtos"));
        assertEquals(List.of("1", "2"), appliedVersions(schema));
        assertEquals("BASELINE", migrationType(schema, "1"));
        assertEquals("SQL", migrationType(schema, "2"));
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection(
                POSTGRES.getJdbcUrl(),
                POSTGRES.getUsername(),
                POSTGRES.getPassword());
    }

    private boolean tableExists(String schema, String table) throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT to_regclass('" + schema + "." + table + "') IS NOT NULL")) {
            result.next();
            return result.getBoolean(1);
        }
    }

    private List<String> appliedVersions(String schema) throws Exception {
        List<String> versions = new ArrayList<>();
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT version FROM " + schema + ".flyway_schema_history "
                             + "WHERE success = TRUE AND version IS NOT NULL ORDER BY installed_rank")) {
            while (result.next()) {
                versions.add(result.getString(1));
            }
        }
        return versions;
    }

    private String migrationType(String schema, String version) throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(
                     "SELECT type FROM " + schema + ".flyway_schema_history "
                             + "WHERE version = '" + version + "' AND success = TRUE")) {
            if (!result.next()) {
                throw new AssertionError("Migração " + version + " não encontrada");
            }
            return result.getString(1);
        }
    }
}
