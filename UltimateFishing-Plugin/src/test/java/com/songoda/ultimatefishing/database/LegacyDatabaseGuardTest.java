package com.songoda.ultimatefishing.database;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LegacyDatabaseGuardTest {
    @TempDir
    Path tempDir;

    @Test
    void rejectsLegacyConfigWithoutRewritingIt() throws Exception {
        Path config = tempDir.resolve("database.yml");
        String contents = "Connection Settings:\n  Type: 'sQLite'\n";
        Files.writeString(config, contents);
        assertTrue(LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing").contains("3.x"));
        assertEquals(contents, Files.readString(config));
        assertFalse(Files.exists(tempDir.resolve("ultimatefishing.mv.db")));
    }

    @Test
    void rejectsAStandaloneOldDatabaseBeforeAReplacementFileIsCreated() throws Exception {
        Path old = tempDir.resolve("ultimatefishing.db");
        Files.writeString(old, "old database");
        String problem = LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing");
        assertTrue(problem.contains("ultimatefishing.db"));
        assertTrue(problem.contains("H2"));
        assertEquals("old database", Files.readString(old));
        assertFalse(Files.exists(tempDir.resolve("players.yml")));
    }

    @Test
    void permitsH2AfterConversionAndRecognizesAnExistingMigrationMarker() throws Exception {
        Files.createFile(tempDir.resolve("ultimatefishing.db"));
        Path h2 = Files.createFile(tempDir.resolve("ultimatefishing.mv.db"));
        assertNull(LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing"));
        Files.delete(h2);
        Files.writeString(tempDir.resolve("players.yml"), "Migration:\n  Legacy Caught Imported: true\n");
        assertNull(LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing"));
    }

    @Test
    void permitsFreshInstallAndSupportedRemoteConfiguration() throws Exception {
        assertNull(LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing"));
        Files.createFile(tempDir.resolve("ultimatefishing.db"));
        for (String type : new String[]{"MySQL", "MariaDB"}) {
            Files.writeString(tempDir.resolve("database.yml"), "Connection Settings:\n  Type: " + type + "\n");
            assertNull(LegacyDatabaseGuard.startupProblem(tempDir, "ultimatefishing"));
        }
    }
}
