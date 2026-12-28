package com.skyflow;

import com.skyflow.config.Credentials;
import com.skyflow.config.VaultConfig;
import com.skyflow.enums.Env;
import com.skyflow.errors.ErrorMessage;
import com.skyflow.errors.SkyflowException;
import com.skyflow.utils.validations.Validations;
import org.junit.After;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class VaultClientTests {

    private static final Path ENV_FILE = Paths.get(".env");
    private byte[] originalEnvFile;

    // Some tests write a .env file in the working directory; the original is put back after each.
    @Before
    public void saveEnvFile() throws IOException {
        originalEnvFile = Files.exists(ENV_FILE) ? Files.readAllBytes(ENV_FILE) : null;
    }

    @After
    public void restoreEnvFile() throws IOException {
        if (originalEnvFile != null) {
            Files.write(ENV_FILE, originalEnvFile);
        } else {
            Files.deleteIfExists(ENV_FILE);
        }
    }

    private static void writeEnvVaultUrl(String url) throws IOException {
        Files.write(ENV_FILE, ("VAULT_URL=" + url + "\n").getBytes(StandardCharsets.UTF_8));
    }

    private static VaultConfig buildConfig(String vaultId, String clusterId, Credentials credentials) {
        VaultConfig config = new VaultConfig();
        config.setVaultId(vaultId);
        config.setClusterId(clusterId);
        config.setEnv(Env.DEV);
        if (credentials != null) {
            config.setCredentials(credentials);
        }
        return config;
    }

    // ── updateVaultUrl priority order ────────────────────────────────────────

    @Test
    public void testUpdateVaultURL_usesExplicitVaultURLOverClusterId() throws SkyflowException {
        VaultConfig config = buildConfig("vault1", "cluster1", null);
        config.setVaultUrl("https://custom.example.com");

        VaultClient client = new VaultClient(config, null);

        Assert.assertEquals("https://custom.example.com", client.currentVaultURL);
    }

    @Test
    public void testUpdateVaultURL_constructsFromClusterIdWhenNoVaultURL() throws SkyflowException {
        VaultConfig config = buildConfig("vault1", "cluster1", null);

        VaultClient client = new VaultClient(config, null);

        Assert.assertEquals("https://cluster1.skyvault.skyflowapis.dev", client.currentVaultURL);
    }

    @Test
    public void testUpdateVaultURL_vaultConfigWinsOverVaultUrlInEnvFile() throws Exception {
        Assume.assumeTrue("VAULT_URL is set in this environment", System.getenv("VAULT_URL") == null);
        writeEnvVaultUrl("https://env.example.com");

        VaultClient fromCluster = new VaultClient(buildConfig("vault1", "cluster1", null), null);
        Assert.assertEquals("https://cluster1.skyvault.skyflowapis.dev", fromCluster.currentVaultURL);

        VaultConfig explicit = buildConfig("vault1", "cluster1", null);
        explicit.setVaultUrl("https://custom.example.com");
        Assert.assertEquals("https://custom.example.com", new VaultClient(explicit, null).currentVaultURL);
    }

    @Test
    public void testUpdateVaultURL_vaultUrlInEnvFileIsTheFallback() throws Exception {
        Assume.assumeTrue("VAULT_URL is set in this environment", System.getenv("VAULT_URL") == null);
        writeEnvVaultUrl("https://env.example.com");
        VaultConfig config = new VaultConfig();
        config.setVaultId("vault1");

        Validations.validateVaultConfiguration(config);
        Assert.assertEquals("https://env.example.com", new VaultClient(config, null).currentVaultURL);
    }

    @Test
    public void testValidateVaultConfiguration_noVaultUrlSourceIsRejected() throws Exception {
        Assume.assumeTrue("VAULT_URL is set in this environment", System.getenv("VAULT_URL") == null);
        Files.deleteIfExists(ENV_FILE);
        VaultConfig config = new VaultConfig();
        config.setVaultId("vault1");
        try {
            Validations.validateVaultConfiguration(config);
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertEquals(ErrorMessage.EitherVaultUrlOrClusterIdRequired.getMessage(), e.getMessage());
        }
    }

    // ── setBearerToken ────────────────────────────────────────────────────────

    @Test
    public void testSetBearerToken_usesApiKeyDirectly() throws SkyflowException {
        Credentials creds = new Credentials();
        creds.setApiKey("sky-ab123-abcd1234cdef1234abcd4321cdef4321");
        VaultConfig config = buildConfig("vault1", "cluster1", creds);

        VaultClient client = new VaultClient(config, null);
        client.setBearerToken();

        Assert.assertEquals("sky-ab123-abcd1234cdef1234abcd4321cdef4321", client.token);
    }

    @Test
    public void testSetBearerToken_reusesNonExpiredToken() throws SkyflowException {
        Credentials creds = new Credentials();
        creds.setToken("x.eyJleHAiOjk5OTk5OTk5OTl9.y");
        VaultConfig config = buildConfig("vault1", "cluster1", creds);

        VaultClient client = new VaultClient(config, null);
        client.setBearerToken();
        String firstToken = client.token;
        client.setBearerToken();

        Assert.assertEquals(firstToken, client.token);
    }

    @Test
    public void testSetBearerToken_invalidCredentialsThrows() {
        Credentials creds = new Credentials();
        creds.setApiKey("not-a-valid-api-key");
        VaultConfig config = buildConfig("vault1", "cluster1", creds);

        try {
            VaultClient client = new VaultClient(config, null);
            client.setBearerToken();
            Assert.fail("Should have thrown an exception");
        } catch (SkyflowException e) {
            Assert.assertNotNull(e.getMessage());
        }
    }

    // ── getRecordsApi ─────────────────────────────────────────────────────────

    @Test
    public void testGetRecordsApi_availableAfterSetBearerToken() throws SkyflowException {
        Credentials creds = new Credentials();
        creds.setApiKey("sky-ab123-abcd1234cdef1234abcd4321cdef4321");
        VaultConfig config = buildConfig("vault1", "cluster1", creds);

        VaultClient client = new VaultClient(config, null);
        client.setBearerToken();

        Assert.assertNotNull(client.getRecordsApi());
    }

    // ── setCommonCredentials ──────────────────────────────────────────────────

    @Test
    public void testSetCommonCredentials_vaultSpecificCredentialsTakePriority() throws SkyflowException {
        Credentials vaultCreds = new Credentials();
        vaultCreds.setToken("vault-specific-token");
        VaultConfig config = buildConfig("vault1", "cluster1", vaultCreds);

        VaultClient client = new VaultClient(config, null);
        Credentials commonCreds = new Credentials();
        commonCreds.setToken("common-token");
        client.setCommonCredentials(commonCreds);
        client.setBearerToken();

        Assert.assertEquals("vault-specific-token", client.token);
    }

    @Test
    public void testSetCommonCredentials_usedWhenNoVaultSpecificCredentials() throws SkyflowException {
        VaultConfig config = buildConfig("vault1", "cluster1", null);

        VaultClient client = new VaultClient(config, null);
        Credentials commonCreds = new Credentials();
        commonCreds.setToken("common-token");
        client.setCommonCredentials(commonCreds);
        client.setBearerToken();

        Assert.assertEquals("common-token", client.token);
    }

    // ── getSignedUrlHttpClient ────────────────────────────────────────────────

    @Test
    public void testSignedUrlHttpClient_liftsCallTimeoutButKeepsTheOtherLimits() throws SkyflowException {
        VaultConfig config = buildConfig("vault1", "cluster1", null);
        config.setTimeout(30);
        config.setConnectTimeout(5);
        config.setReadTimeout(7);
        config.setWriteTimeout(9);
        VaultClient client = new VaultClient(config, null);
        client.updateExecutorInHTTP();

        okhttp3.OkHttpClient upload = client.getSignedUrlHttpClient();

        // vault calls keep their overall ceiling; the upload client has none
        Assert.assertEquals(30_000, client.sharedHttpClient.callTimeoutMillis());
        Assert.assertEquals(0, upload.callTimeoutMillis());
        Assert.assertEquals(5_000, upload.connectTimeoutMillis());
        Assert.assertEquals(7_000, upload.readTimeoutMillis());
        Assert.assertEquals(9_000, upload.writeTimeoutMillis());
        Assert.assertTrue(upload.interceptors().isEmpty());
        Assert.assertTrue(upload.networkInterceptors().isEmpty());
        Assert.assertSame(client.sharedHttpClient.connectionPool(), upload.connectionPool());
    }

    @Test
    public void testSignedUrlHttpClient_beforeTheVaultClientIsBuiltHasNoCallTimeout() throws SkyflowException {
        VaultClient client = new VaultClient(buildConfig("vault1", "cluster1", null), null);

        okhttp3.OkHttpClient upload = client.getSignedUrlHttpClient();

        Assert.assertEquals(0, upload.callTimeoutMillis());
        Assert.assertTrue(upload.interceptors().isEmpty());
    }

    @Test
    public void testSignedUrlHttpClient_isReusedUntilTheVaultClientIsRebuilt() throws SkyflowException {
        VaultClient client = new VaultClient(buildConfig("vault1", "cluster1", null), null);
        client.updateExecutorInHTTP();

        okhttp3.OkHttpClient first = client.getSignedUrlHttpClient();
        Assert.assertSame("one upload client per vault client, not one per file",
                first, client.getSignedUrlHttpClient());

        client.sharedHttpClient = null;
        client.updateExecutorInHTTP();
        okhttp3.OkHttpClient rebuilt = client.getSignedUrlHttpClient();
        Assert.assertNotSame("a rebuilt vault client gets a matching upload client", first, rebuilt);
        Assert.assertSame(client.sharedHttpClient.connectionPool(), rebuilt.connectionPool());
    }
}
