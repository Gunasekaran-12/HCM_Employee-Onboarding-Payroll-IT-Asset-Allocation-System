package com.company.hcm.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * In local MySQL development ('dev' profile), safely archives any pre-Flyway legacy
 * tables before running Flyway V1/V2 migrations so Hibernate schema validation passes
 * without deleting existing user data or failing on non-empty pre-Flyway schemas.
 */
@Configuration
@Profile("dev")
@Slf4j
public class DevFlywayConfig {

    private static final DateTimeFormatter ARCHIVE_SUFFIX_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Bean
    public FlywayMigrationStrategy devFlywayMigrationStrategy() {
        return flyway -> {
            DataSource ds = flyway.getConfiguration().getDataSource();
            try (Connection conn = ds.getConnection()) {
                String dbProduct = conn.getMetaData().getDatabaseProductName();
                if (dbProduct != null && dbProduct.toLowerCase().contains("mysql")) {
                    archivePreFlywayTablesIfPresent(conn);
                }
            } catch (Exception ex) {
                log.warn("Pre-Flyway legacy schema check encountered an issue; proceeding with standard Flyway migrate: {}",
                        ex.getMessage());
            }
            flyway.migrate();
        };
    }

    private void archivePreFlywayTablesIfPresent(Connection conn) throws Exception {
        String currentSchema;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT DATABASE()")) {
            if (!rs.next() || rs.getString(1) == null) {
                return;
            }
            currentSchema = rs.getString(1);
        }

        if (!isSafeIdentifier(currentSchema)) {
            return;
        }

        List<String> existingTables = new ArrayList<>();
        String query = "SELECT table_name FROM information_schema.tables " +
                "WHERE table_schema = ? AND table_type = 'BASE TABLE'";
        try (PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, currentSchema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tbl = rs.getString(1);
                    if (tbl != null) {
                        existingTables.add(tbl);
                    }
                }
            }
        }

        boolean hasFlywayHistory = existingTables.stream()
                .anyMatch(t -> "flyway_schema_history".equalsIgnoreCase(t));

        if (existingTables.isEmpty() || hasFlywayHistory) {
            return;
        }

        String archiveSchema = currentSchema + "_legacy_" + LocalDateTime.now().format(ARCHIVE_SUFFIX_FORMAT);
        if (!isSafeIdentifier(archiveSchema)) {
            return;
        }

        log.warn("Found {} pre-Flyway legacy tables in `{}` without flyway_schema_history. Archiving to `{}`...",
                existingTables.size(), currentSchema, archiveSchema);

        try (Statement st = conn.createStatement()) {
            st.execute("CREATE DATABASE IF NOT EXISTS `" + archiveSchema + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            st.execute("SET FOREIGN_KEY_CHECKS = 0");
            try {
                for (String tableName : existingTables) {
                    if (isSafeIdentifier(tableName)) {
                        st.execute("RENAME TABLE `" + currentSchema + "`.`" + tableName + "` TO `"
                                + archiveSchema + "`.`" + tableName + "`");
                    }
                }
            } finally {
                st.execute("SET FOREIGN_KEY_CHECKS = 1");
            }
        }

        log.info("Successfully archived {} legacy tables to `{}`. `{}` is now ready for clean Flyway migration.",
                existingTables.size(), archiveSchema, currentSchema);
    }

    private boolean isSafeIdentifier(String identifier) {
        return identifier != null && identifier.matches("^[a-zA-Z0-9_]+$");
    }
}
