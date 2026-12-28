package com.skyflow.utils;

import com.skyflow.config.VaultConfig;
import com.skyflow.enums.Env;
import com.skyflow.errors.ErrorMessage;
import com.skyflow.errors.SkyflowException;
import com.skyflow.logs.ErrorLogs;
import com.skyflow.utils.logger.LogUtil;
import com.skyflow.utils.validations.Validations;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

/**
 * The deprecated VAULT_URL setting: VaultConfig always wins, VAULT_URL is only a fallback, and
 * both using it and ignoring it are logged once.
 */
@SuppressWarnings("deprecation")
public class VaultUrlEnvTests {

    private static final Path ENV_FILE = Paths.get(".env");
    private static final String CLUSTER_URL = "https://cluster1.skyvault.skyflowapis.dev";

    private byte[] originalEnvFile;
    private final List<String> errorLogs = new ArrayList<>();
    private final Handler capture = new Handler() {
        @Override
        public void publish(LogRecord record) {
            errorLogs.add(record.getMessage());
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };

    @Before
    public void setUp() throws IOException {
        // A real VAULT_URL variable would take precedence over the .env file these tests write.
        Assume.assumeTrue("VAULT_URL is set in this environment", System.getenv(Utils.VAULT_URL_ENV_NAME) == null);
        originalEnvFile = Files.exists(ENV_FILE) ? Files.readAllBytes(ENV_FILE) : null;
        Files.deleteIfExists(ENV_FILE);
        Utils.resetVaultUrlNotices();
        LogUtil.printErrorLog("vault url env tests");  // makes sure the logger is set up
        Logger.getLogger(LogUtil.class.getName()).addHandler(capture);
        errorLogs.clear();
    }

    @After
    public void tearDown() throws IOException {
        Logger.getLogger(LogUtil.class.getName()).removeHandler(capture);
        Utils.resetVaultUrlNotices();
        if (originalEnvFile != null) {
            Files.write(ENV_FILE, originalEnvFile);
        } else {
            Files.deleteIfExists(ENV_FILE);
        }
    }

    private static void writeEnvVaultUrl(String url) throws IOException {
        Files.write(ENV_FILE, ("VAULT_URL=" + url + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private int count(ErrorLogs log) {
        int n = 0;
        for (String message : errorLogs) {
            if (message.contains(log.getLog())) {
                n++;
            }
        }
        return n;
    }

    // ── getEnvVaultUrl ────────────────────────────────────────────────────────

    @Test
    public void getEnvVaultUrlIsNullWhenNothingSetsIt() throws Exception {
        assertNull(Utils.getEnvVaultUrl());
    }

    @Test
    public void getEnvVaultUrlReadsTheEnvFile() throws Exception {
        writeEnvVaultUrl("https://env.example.com");
        assertEquals("https://env.example.com", Utils.getEnvVaultUrl());
    }

    @Test
    public void getEnvVaultUrlRejectsAnEmptyValue() throws Exception {
        writeEnvVaultUrl("");
        try {
            Utils.getEnvVaultUrl();
            fail("expected SkyflowException");
        } catch (SkyflowException e) {
            assertEquals(ErrorMessage.EmptyVaultUrl.getMessage(), e.getMessage());
        }
    }

    @Test
    public void getEnvVaultUrlRejectsANonHttpsUrl() throws Exception {
        writeEnvVaultUrl("http://env.example.com");
        try {
            Utils.getEnvVaultUrl();
            fail("expected SkyflowException");
        } catch (SkyflowException e) {
            assertEquals(ErrorMessage.InvalidVaultUrlFormat.getMessage(), e.getMessage());
        }
    }

    // ── resolveVaultUrl ───────────────────────────────────────────────────────

    @Test
    public void configVaultUrlWinsOverVaultUrlEnvAndTheIgnoredValueIsLoggedOnce() throws Exception {
        writeEnvVaultUrl("https://env.example.com");
        assertEquals("https://config.example.com",
                Utils.resolveVaultUrl("https://config.example.com", null, Env.DEV));
        assertEquals("https://config.example.com",
                Utils.resolveVaultUrl("https://config.example.com", "cluster1", Env.DEV));
        assertEquals(1, count(ErrorLogs.VAULT_URL_ENV_IGNORED));
        assertEquals(0, count(ErrorLogs.VAULT_URL_ENV_DEPRECATED));
    }

    @Test
    public void clusterIdWinsOverVaultUrlEnv() throws Exception {
        writeEnvVaultUrl("https://env.example.com");
        assertEquals(CLUSTER_URL, Utils.resolveVaultUrl(null, "cluster1", Env.DEV));
    }

    @Test
    public void anInvalidVaultUrlEnvIsIgnoredWhenTheConfigIsSet() throws Exception {
        writeEnvVaultUrl("http://not-https.example.com");
        assertEquals(CLUSTER_URL, Utils.resolveVaultUrl(null, "cluster1", Env.DEV));
    }

    @Test
    public void vaultUrlEnvIsTheFallbackAndItsDeprecationIsLoggedOnce() throws Exception {
        writeEnvVaultUrl("https://env.example.com");
        assertEquals("https://env.example.com", Utils.resolveVaultUrl(null, null, Env.DEV));
        assertEquals("https://env.example.com", Utils.resolveVaultUrl("", "  ", Env.DEV));
        assertEquals(1, count(ErrorLogs.VAULT_URL_ENV_DEPRECATED));
        assertEquals(0, count(ErrorLogs.VAULT_URL_ENV_IGNORED));
    }

    @Test
    public void nothingIsLoggedWithoutVaultUrlEnv() throws Exception {
        assertEquals(CLUSTER_URL, Utils.resolveVaultUrl(null, "cluster1", Env.DEV));
        assertEquals(0, count(ErrorLogs.VAULT_URL_ENV_IGNORED));
        assertEquals(0, count(ErrorLogs.VAULT_URL_ENV_DEPRECATED));
    }

    @Test
    public void anInvalidVaultUrlEnvFailsWhenItIsTheFallback() throws Exception {
        writeEnvVaultUrl("http://not-https.example.com");
        try {
            Utils.resolveVaultUrl(null, null, Env.DEV);
            fail("expected SkyflowException");
        } catch (SkyflowException e) {
            assertEquals(ErrorMessage.InvalidVaultUrlFormat.getMessage(), e.getMessage());
        }
    }

    // ── validation ────────────────────────────────────────────────────────────

    private static VaultConfig configWith(String clusterId) {
        VaultConfig config = new VaultConfig();
        config.setVaultId("vault1");
        config.setClusterId(clusterId);
        return config;
    }

    @Test
    public void validationAcceptsVaultUrlEnvInPlaceOfVaultUrlAndClusterId() throws Exception {
        writeEnvVaultUrl("https://env.example.com");
        Validations.validateVaultConfiguration(configWith(null));
        Validations.validateVaultConfiguration(configWith("  "));
    }

    @Test
    public void validationStillRequiresAVaultUrlSource() throws Exception {
        try {
            Validations.validateVaultConfiguration(configWith(null));
            fail("expected SkyflowException");
        } catch (SkyflowException e) {
            assertEquals(ErrorMessage.EitherVaultUrlOrClusterIdRequired.getMessage(), e.getMessage());
        }
        try {
            Validations.validateVaultConfiguration(configWith("  "));
            fail("expected SkyflowException");
        } catch (SkyflowException e) {
            assertEquals(com.skyflow.errors.BaseErrorMessage.EmptyClusterId.getMessage(), e.getMessage());
        }
    }

    @Test
    public void validationIgnoresVaultUrlEnvWhenClusterIdIsSet() throws Exception {
        writeEnvVaultUrl("http://not-https.example.com");
        Validations.validateVaultConfiguration(configWith("cluster1"));
    }
}
