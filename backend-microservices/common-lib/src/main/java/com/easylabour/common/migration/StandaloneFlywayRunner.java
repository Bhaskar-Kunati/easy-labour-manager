package com.easylabour.common.migration;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.flywaydb.core.api.output.MigrateOutput;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Map;

public class StandaloneFlywayRunner {

    private static final Map<String, String> SERVICE_DB_MAP = Map.of(
        "auth-service", "eta_auth_db",
        "user-service", "eta_user_db",
        "booking-service", "eta_booking_db",
        "catalog-service", "eta_catalog_db",
        "payment-service", "eta_payment_db",
        "notification-service", "eta_notification_db",
        "review-service", "eta_review_db",
        "wallet-service", "eta_wallet_db"
    );

    public static void main(String[] args) {
        int exitCode = execute(args, System.getenv("PGPASSWORD"));
        System.exit(exitCode);
    }

    public static int execute(String[] args, String password) {
        if (args == null || args.length == 0) {
            System.err.println("ERROR: No service identifier provided.");
            return 1;
        }

        String serviceId = args[0].trim().toLowerCase();
        if (!SERVICE_DB_MAP.containsKey(serviceId)) {
            System.err.println("ERROR: Invalid or unapproved service identifier: " + serviceId);
            return 1;
        }

        String dbName = SERVICE_DB_MAP.get(serviceId);
        if ("el_db".equals(dbName) || "trackingdb".equals(dbName)) {
            System.err.println("FATAL: Access to legacy database or unauthorized database is strictly prohibited: " + dbName);
            return 1;
        }

        if (!validateCredentials(password)) {
            System.err.println("FATAL: PGPASSWORD environment variable is missing, empty, or whitespace-only.");
            return 1;
        }

        String jdbcUrl = String.format("jdbc:postgresql://127.0.0.1:5433/%s", dbName);

        System.out.println("=== Standalone Flyway Runner ===");
        System.out.println("Service: " + serviceId);
        System.out.println("Target DB: " + dbName);
        System.out.println("URL: " + jdbcUrl);

        try {
            validateJdbcEndpoint(jdbcUrl);
            verifyDatabaseIdentity(jdbcUrl, "el_user", password, dbName);

            Flyway flyway = Flyway.configure()
                    .dataSource(jdbcUrl, "el_user", password)
                    .locations("classpath:db/migration")
                    .load();

            MigrateResult result = flyway.migrate();
            if (!result.success) {
                System.err.println("ERROR: Flyway migration failed.");
                return 1;
            }

            System.out.println("SUCCESS: Migrations applied successfully. Count: " + result.migrations.size());
            for (MigrateOutput m : result.migrations) {
                System.out.println(" - Version " + m.version + ": " + m.description);
            }
            return 0;

        } catch (Exception e) {
            System.err.println("FATAL: Exception during migration execution: " + e.getMessage());
            e.printStackTrace();
            return 1;
        }
    }

    public static boolean validateCredentials(String password) {
        return password != null && !password.trim().isEmpty();
    }

    public static void validateJdbcEndpoint(String jdbcUrl) {
        if (jdbcUrl == null || !jdbcUrl.startsWith("jdbc:postgresql://")) {
            throw new IllegalArgumentException("FATAL: Invalid JDBC URL format.");
        }
        if (!jdbcUrl.contains("127.0.0.1:5433")) {
            throw new IllegalStateException("FATAL: Unapproved JDBC endpoint! Expected 127.0.0.1:5433, got URL: " + jdbcUrl);
        }
    }

    public static void verifyDatabaseIdentity(String jdbcUrl, String user, String password, String expectedDb) throws Exception {
        try (Connection conn = DriverManager.getConnection(jdbcUrl, user, password)) {
            verifyDatabaseIdentity(conn, expectedDb);
        }
    }

    public static void verifyDatabaseIdentity(Connection conn, String expectedDb) throws Exception {
        // 1. Database name check
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT current_database();")) {
            if (rs.next()) {
                String connectedDb = rs.getString(1);
                if (!expectedDb.equals(connectedDb)) {
                    throw new IllegalStateException("FATAL: Connected database mismatch! Expected '" + expectedDb + "', but connected to '" + connectedDb + "'");
                }
            } else {
                throw new IllegalStateException("FATAL: Could not verify current database identity.");
            }
        }

        // 2. User role check
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT current_user;")) {
            if (rs.next()) {
                String currentUser = rs.getString(1);
                if (!"el_user".equals(currentUser)) {
                    throw new IllegalStateException("FATAL: Database user identity mismatch! Expected 'el_user', but connected as '" + currentUser + "'");
                }
            } else {
                throw new IllegalStateException("FATAL: Could not verify database user identity.");
            }
        }

        // 3. PostgreSQL major version check (expected major version 15)
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SHOW server_version;")) {
            if (rs.next()) {
                String versionStr = rs.getString(1);
                int majorVersion = parseMajorVersion(versionStr);
                if (majorVersion != 15) {
                    throw new IllegalStateException("FATAL: PostgreSQL major version mismatch! Expected major version 15, but found server version: " + versionStr);
                }
            } else {
                throw new IllegalStateException("FATAL: Could not verify PostgreSQL server version.");
            }
        }
    }

    public static int parseMajorVersion(String versionStr) {
        if (versionStr == null || versionStr.trim().isEmpty()) {
            return -1;
        }
        String[] parts = versionStr.trim().split("[\\.-]");
        try {
            return Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static boolean isValidService(String serviceId) {
        if (serviceId == null) return false;
        return SERVICE_DB_MAP.containsKey(serviceId.trim().toLowerCase());
    }

    public static String getMappedDatabase(String serviceId) {
        if (!isValidService(serviceId)) return null;
        return SERVICE_DB_MAP.get(serviceId.trim().toLowerCase());
    }
}
