package com.easylabour.common.migration;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.flywaydb.core.api.output.MigrateResult;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StandaloneFlywayRunnerTest {

    @Test
    void testValidServices() {
        assertTrue(StandaloneFlywayRunner.isValidService("auth-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("user-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("booking-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("catalog-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("payment-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("notification-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("review-service"));
        assertTrue(StandaloneFlywayRunner.isValidService("wallet-service"));
    }

    @Test
    void testInvalidServices() {
        assertFalse(StandaloneFlywayRunner.isValidService("unknown-service"));
        assertFalse(StandaloneFlywayRunner.isValidService("el_db"));
        assertFalse(StandaloneFlywayRunner.isValidService("trackingdb"));
        assertFalse(StandaloneFlywayRunner.isValidService("api-gateway"));
        assertFalse(StandaloneFlywayRunner.isValidService("admin-service"));
        assertFalse(StandaloneFlywayRunner.isValidService(""));
        assertFalse(StandaloneFlywayRunner.isValidService(null));
    }

    @Test
    void testMappedDatabases() {
        assertEquals("eta_auth_db", StandaloneFlywayRunner.getMappedDatabase("auth-service"));
        assertEquals("eta_user_db", StandaloneFlywayRunner.getMappedDatabase("user-service"));
        assertEquals("eta_booking_db", StandaloneFlywayRunner.getMappedDatabase("booking-service"));
        assertEquals("eta_catalog_db", StandaloneFlywayRunner.getMappedDatabase("catalog-service"));
        assertEquals("eta_payment_db", StandaloneFlywayRunner.getMappedDatabase("payment-service"));
        assertEquals("eta_notification_db", StandaloneFlywayRunner.getMappedDatabase("notification-service"));
        assertEquals("eta_review_db", StandaloneFlywayRunner.getMappedDatabase("review-service"));
        assertEquals("eta_wallet_db", StandaloneFlywayRunner.getMappedDatabase("wallet-service"));
        assertNull(StandaloneFlywayRunner.getMappedDatabase("el_db"));
        assertNull(StandaloneFlywayRunner.getMappedDatabase("trackingdb"));
    }

    @Test
    void testCredentialValidation() {
        assertFalse(StandaloneFlywayRunner.validateCredentials(null));
        assertFalse(StandaloneFlywayRunner.validateCredentials(""));
        assertFalse(StandaloneFlywayRunner.validateCredentials("   "));
        assertTrue(StandaloneFlywayRunner.validateCredentials("password123"));
    }

    @Test
    void testValidateJdbcEndpoint() {
        assertDoesNotThrow(() -> StandaloneFlywayRunner.validateJdbcEndpoint("jdbc:postgresql://127.0.0.1:5433/eta_auth_db"));
        
        assertThrows(IllegalArgumentException.class, () -> StandaloneFlywayRunner.validateJdbcEndpoint("invalid-url"));
        assertThrows(IllegalStateException.class, () -> StandaloneFlywayRunner.validateJdbcEndpoint("jdbc:postgresql://127.0.0.1:5432/eta_auth_db"));
        assertThrows(IllegalStateException.class, () -> StandaloneFlywayRunner.validateJdbcEndpoint("jdbc:postgresql://localhost:5433/eta_auth_db"));
    }

    @Test
    void testParseMajorVersion() {
        assertEquals(15, StandaloneFlywayRunner.parseMajorVersion("15.4"));
        assertEquals(13, StandaloneFlywayRunner.parseMajorVersion("13.23"));
        assertEquals(16, StandaloneFlywayRunner.parseMajorVersion("16.1-1.pgdg110+1"));
        assertEquals(-1, StandaloneFlywayRunner.parseMajorVersion(null));
        assertEquals(-1, StandaloneFlywayRunner.parseMajorVersion(""));
        assertEquals(-1, StandaloneFlywayRunner.parseMajorVersion("abc"));
    }

    @Test
    void testExecuteRejectsUnknownService() {
        int exitCode = StandaloneFlywayRunner.execute(new String[]{"unknown-service"}, "validpassword");
        assertEquals(1, exitCode);
    }

    @Test
    void testExecuteRejectsMissingPassword() {
        int exitCode = StandaloneFlywayRunner.execute(new String[]{"auth-service"}, null);
        assertEquals(1, exitCode);
    }

    @Test
    void testExecuteRejectsEmptyPassword() {
        int exitCode = StandaloneFlywayRunner.execute(new String[]{"auth-service"}, "   ");
        assertEquals(1, exitCode);
    }

    @Test
    void testVerifyDatabaseIdentityMatching() throws Exception {
        Connection conn = mock(Connection.class);
        Statement stmt = mock(Statement.class);
        ResultSet rsDb = mock(ResultSet.class);
        ResultSet rsUser = mock(ResultSet.class);
        ResultSet rsVer = mock(ResultSet.class);

        when(conn.createStatement()).thenReturn(stmt);
        when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
        when(rsDb.next()).thenReturn(true);
        when(rsDb.getString(1)).thenReturn("eta_auth_db");

        when(stmt.executeQuery("SELECT current_user;")).thenReturn(rsUser);
        when(rsUser.next()).thenReturn(true);
        when(rsUser.getString(1)).thenReturn("el_user");

        when(stmt.executeQuery("SHOW server_version;")).thenReturn(rsVer);
        when(rsVer.next()).thenReturn(true);
        when(rsVer.getString(1)).thenReturn("15.4");

        assertDoesNotThrow(() -> StandaloneFlywayRunner.verifyDatabaseIdentity(conn, "eta_auth_db"));

        verify(rsDb).close();
        verify(rsUser).close();
        verify(rsVer).close();
        verify(stmt, times(3)).close();
    }

    @Test
    void testVerifyDatabaseIdentityDatabaseMismatch() throws Exception {
        Connection conn = mock(Connection.class);
        Statement stmt = mock(Statement.class);
        ResultSet rsDb = mock(ResultSet.class);

        when(conn.createStatement()).thenReturn(stmt);
        when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
        when(rsDb.next()).thenReturn(true);
        when(rsDb.getString(1)).thenReturn("el_db");

        Exception ex = assertThrows(IllegalStateException.class, () -> {
            StandaloneFlywayRunner.verifyDatabaseIdentity(conn, "eta_auth_db");
        });
        assertTrue(ex.getMessage().contains("mismatch"));

        verify(rsDb).close();
        verify(stmt).close();
    }

    @Test
    void testVerifyDatabaseIdentityUserMismatch() throws Exception {
        Connection conn = mock(Connection.class);
        Statement stmt = mock(Statement.class);
        ResultSet rsDb = mock(ResultSet.class);
        ResultSet rsUser = mock(ResultSet.class);

        when(conn.createStatement()).thenReturn(stmt);
        when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
        when(rsDb.next()).thenReturn(true);
        when(rsDb.getString(1)).thenReturn("eta_auth_db");

        when(stmt.executeQuery("SELECT current_user;")).thenReturn(rsUser);
        when(rsUser.next()).thenReturn(true);
        when(rsUser.getString(1)).thenReturn("postgres");

        Exception ex = assertThrows(IllegalStateException.class, () -> {
            StandaloneFlywayRunner.verifyDatabaseIdentity(conn, "eta_auth_db");
        });
        assertTrue(ex.getMessage().contains("user identity mismatch"));

        verify(rsDb).close();
        verify(rsUser).close();
        verify(stmt, times(2)).close();
    }

    @Test
    void testVerifyDatabaseIdentityVersionMismatch() throws Exception {
        Connection conn = mock(Connection.class);
        Statement stmt = mock(Statement.class);
        ResultSet rsDb = mock(ResultSet.class);
        ResultSet rsUser = mock(ResultSet.class);
        ResultSet rsVer = mock(ResultSet.class);

        when(conn.createStatement()).thenReturn(stmt);
        when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
        when(rsDb.next()).thenReturn(true);
        when(rsDb.getString(1)).thenReturn("eta_auth_db");

        when(stmt.executeQuery("SELECT current_user;")).thenReturn(rsUser);
        when(rsUser.next()).thenReturn(true);
        when(rsUser.getString(1)).thenReturn("el_user");

        when(stmt.executeQuery("SHOW server_version;")).thenReturn(rsVer);
        when(rsVer.next()).thenReturn(true);
        when(rsVer.getString(1)).thenReturn("13.23");

        Exception ex = assertThrows(IllegalStateException.class, () -> {
            StandaloneFlywayRunner.verifyDatabaseIdentity(conn, "eta_auth_db");
        });
        assertTrue(ex.getMessage().contains("major version mismatch"));

        verify(rsDb).close();
        verify(rsUser).close();
        verify(rsVer).close();
        verify(stmt, times(3)).close();
    }

    @Test
    void testExecuteFlywayNeverInvokedOnIdentityFailure() throws Exception {
        try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class);
             MockedStatic<Flyway> flywayMock = mockStatic(Flyway.class)) {

            Connection conn = mock(Connection.class);
            Statement stmt = mock(Statement.class);
            ResultSet rsDb = mock(ResultSet.class);
            driverManagerMock.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString())).thenReturn(conn);
            when(conn.createStatement()).thenReturn(stmt);
            when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
            when(rsDb.next()).thenReturn(true);
            when(rsDb.getString(1)).thenReturn("wrong_db");

            int exitCode = StandaloneFlywayRunner.execute(new String[]{"auth-service"}, "validpassword");
            assertEquals(1, exitCode);

            // Verify Flyway configure was NEVER called because preflight failed
            flywayMock.verifyNoInteractions();
        }
    }

    @Test
    void testExecuteFlywayExceptionHandling() throws Exception {
        try (MockedStatic<DriverManager> driverManagerMock = mockStatic(DriverManager.class);
             MockedStatic<Flyway> flywayMock = mockStatic(Flyway.class)) {

            Connection conn = mock(Connection.class);
            Statement stmt = mock(Statement.class);
            ResultSet rsDb = mock(ResultSet.class);
            ResultSet rsUser = mock(ResultSet.class);
            ResultSet rsVer = mock(ResultSet.class);
            driverManagerMock.when(() -> DriverManager.getConnection(anyString(), anyString(), anyString())).thenReturn(conn);
            when(conn.createStatement()).thenReturn(stmt);
            when(stmt.executeQuery("SELECT current_database();")).thenReturn(rsDb);
            when(rsDb.next()).thenReturn(true);
            when(rsDb.getString(1)).thenReturn("eta_auth_db");

            when(stmt.executeQuery("SELECT current_user;")).thenReturn(rsUser);
            when(rsUser.next()).thenReturn(true);
            when(rsUser.getString(1)).thenReturn("el_user");

            when(stmt.executeQuery("SHOW server_version;")).thenReturn(rsVer);
            when(rsVer.next()).thenReturn(true);
            when(rsVer.getString(1)).thenReturn("15.4");

            FluentConfiguration config = mock(FluentConfiguration.class);
            flywayMock.when(Flyway::configure).thenReturn(config);
            when(config.dataSource(anyString(), anyString(), anyString())).thenReturn(config);
            when(config.locations(anyString())).thenReturn(config);
            when(config.load()).thenThrow(new RuntimeException("Flyway init error"));

            int exitCode = StandaloneFlywayRunner.execute(new String[]{"auth-service"}, "validpassword");
            assertEquals(1, exitCode);
        }
    }
}
