package com.skyflow;

import java.util.concurrent.TimeUnit;

import com.skyflow.config.Credentials;
import com.skyflow.config.VaultConfig;
import com.skyflow.errors.ErrorMessage;
import com.skyflow.errors.SkyflowException;
import com.skyflow.generated.rest.ApiClient;
import com.skyflow.generated.rest.ApiClientBuilder;
import com.skyflow.generated.rest.resources.files.FilesClient;
import com.skyflow.generated.rest.resources.query.QueryClient;
import com.skyflow.generated.rest.resources.records.RecordsClient;
import com.skyflow.generated.rest.resources.tokens.TokensClient;
import com.skyflow.utils.SkyflowRetryInterceptor;
import com.skyflow.utils.SuccessBodyInterceptor;
import com.skyflow.utils.Utils;

import okhttp3.ConnectionPool;
import okhttp3.OkHttpClient;

public class VaultClient extends BaseVaultClient<VaultConfig> {
    private final ApiClientBuilder apiClientBuilder;
    private ApiClient apiClient;
    // Cached signed-URL upload client and the vault HTTP client it was derived from.
    private OkHttpClient signedUrlHttpClient;
    private OkHttpClient signedUrlHttpClientBase;
    // Client-wide (Skyflow builder) HTTP config; null => fall back to the SDK defaults below.
    private Integer commonTimeout;
    private Integer commonConnectTimeout;
    private Integer commonReadTimeout;
    private Integer commonWriteTimeout;
    private Integer commonMaxRetries;
    private Long commonInitialRetryDelayMillis;
    private Long commonMaxRetryDelayMillis;
    // SDK defaults, used when neither the vault-level nor the client-wide value is set.
    private static final int DEFAULT_TIMEOUT_SECONDS = 60;
    // Retries OFF by default (opt-in) so non-idempotent bulk writes aren't replayed automatically.
    private static final int DEFAULT_MAX_RETRIES = 0;
    private static final long DEFAULT_INITIAL_RETRY_DELAY_MILLIS = 500L;
    private static final long DEFAULT_MAX_RETRY_DELAY_MILLIS = 2000L;

    protected VaultClient(VaultConfig vaultConfig, Credentials credentials) throws SkyflowException {
        super(vaultConfig, credentials);
        this.apiClientBuilder = new ApiClientBuilder();
        this.apiClient = null;
        updateVaultUrl();
    }

    /**
     * Applies the client-wide HTTP settings from the Skyflow builder. Discards the cached HTTP
     * client and ApiClient so the next call rebuilds them with the new values.
     */
    protected void setCommonHttpConfig(Integer timeout, Integer connectTimeout, Integer readTimeout,
                                       Integer writeTimeout, Integer maxRetries,
                                       Long initialRetryDelayMillis, Long maxRetryDelayMillis) {
        this.commonTimeout = timeout;
        this.commonConnectTimeout = connectTimeout;
        this.commonReadTimeout = readTimeout;
        this.commonWriteTimeout = writeTimeout;
        this.commonMaxRetries = maxRetries;
        this.commonInitialRetryDelayMillis = initialRetryDelayMillis;
        this.commonMaxRetryDelayMillis = maxRetryDelayMillis;
        this.sharedHttpClient = null;
        this.apiClient = null;
    }

    /** Resolve a setting: vault-level override, else client-wide default, else the SDK default. */
    private static int resolveInt(Integer vaultLevel, Integer clientLevel, int defaultValue) {
        if (vaultLevel != null) {
            return vaultLevel;
        }
        
        return clientLevel != null ? clientLevel : defaultValue;
    }

    /** Resolve a long setting: vault-level override, else client-wide default, else the SDK default. */
    private static long resolveLong(Long vaultLevel, Long clientLevel, long defaultValue) {
        if (vaultLevel != null) {
            return vaultLevel;
        }
        return clientLevel != null ? clientLevel : defaultValue;
    }

    /**
     * Resolve an optional setting: vault-level override, else client-wide default, else null.
     * Null means "not configured" — the caller leaves the underlying HTTP client default in place.
     */
    private static Integer resolveNullableInt(Integer vaultLevel, Integer clientLevel) {
        return vaultLevel != null ? vaultLevel : clientLevel;
    }

    protected RecordsClient getRecordsApi() {
        return this.apiClient.records();
    }

    protected TokensClient getTokensApi() {
        return this.apiClient.tokens();
    }

    protected QueryClient getQueryApi() {
        return this.apiClient.query();
    }

    protected FilesClient getFilesApi() {
        return this.apiClient.files();
    }

    /**
     * HTTP client for uploading straight to a signed URL. It shares the vault client's connection
     * pool and connect/read/write timeouts but none of its interceptors, so no Authorization header
     * is sent. The overall call timeout is lifted: it bounds a whole vault call, and a large file
     * can take longer than that to transfer while still making steady progress. Redirects are not
     * followed: a 307 or 308 would re-send the file to whatever location the response names,
     * including a plain http one, so a redirect is reported as a failed upload instead.
     */
    protected synchronized OkHttpClient getSignedUrlHttpClient() {
        // Built once per vault client and rebuilt only when the vault client itself is, so every
        // uploaded file reuses it instead of paying for a new OkHttpClient each time.
        if (signedUrlHttpClient == null || signedUrlHttpClientBase != sharedHttpClient) {
            OkHttpClient.Builder builder = sharedHttpClient == null
                    ? new OkHttpClient.Builder()
                    : sharedHttpClient.newBuilder();
            builder.interceptors().clear();
            builder.networkInterceptors().clear();
            signedUrlHttpClient = builder.callTimeout(0, TimeUnit.SECONDS)
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .build();
            signedUrlHttpClientBase = sharedHttpClient;
        }
        return signedUrlHttpClient;
    }

    protected void setCommonCredentials(Credentials commonCredentials) throws SkyflowException {
        this.commonCredentials = commonCredentials;
        super.prioritiseCredentials(this.vaultConfig.getCredentials());
    }

    protected synchronized void setBearerToken() throws SkyflowException {
        try {
            super.setBearerToken(this.vaultConfig.getCredentials());
        } catch (RuntimeException e) {
            // Credential resolution in common wraps unexpected failures in a bare RuntimeException;
            // surface them as a SkyflowException (with the underlying cause) like every other failure.
            Throwable cause = e.getClass() == RuntimeException.class && e.getCause() != null ? e.getCause() : e;
            throw new SkyflowException(cause.getMessage() != null ? cause.getMessage()
                    : ErrorMessage.CredentialResolutionFailed.getMessage(), cause);
        }
        if (apiClient == null) {
            updateExecutorInHTTP();
            this.apiClient = this.apiClientBuilder.build();
        }
    }

    /**
     * Adopts an updated config in place, so a VaultController reference the caller already holds
     * keeps working instead of silently serving the previous config. Discards the cached HTTP and
     * API clients; the bearer token is re-resolved by setBearerToken, which drops it when the
     * effective credentials changed.
     */
    protected void setVaultConfig(VaultConfig vaultConfig) throws SkyflowException {
        this.vaultConfig = vaultConfig;
        this.sharedHttpClient = null;
        this.apiClient = null;
        updateVaultUrl();
    }

    /**
     * Re-resolves the vault URL from the current config. The constructor resolves it once, so a
     * vaultUrl supplied later through updateVaultConfig would otherwise never take effect.
     */
    protected void refreshVaultUrl() throws SkyflowException {
        updateVaultUrl();
    }

    private void updateVaultUrl() throws SkyflowException {
        // The vault URL comes only from the vault config: an explicit vaultUrl, else one built
        // from clusterId and env.
        String vaultUrl = this.vaultConfig.getVaultUrl();
        if (vaultUrl == null || vaultUrl.isEmpty()) {
            vaultUrl = Utils.getVaultUrl(this.vaultConfig.getClusterId(), this.vaultConfig.getEnv());
        }
        this.apiClientBuilder.url(vaultUrl);
        if (!vaultUrl.equals(this.currentVaultURL)) {
            this.currentVaultURL = vaultUrl;
            this.apiClient = null;
        }
    }

    protected void updateExecutorInHTTP() throws SkyflowException {
        if (sharedHttpClient == null) {
            int timeoutSeconds = resolveInt(vaultConfig.getTimeout(), commonTimeout, DEFAULT_TIMEOUT_SECONDS);
            int maxRetries = resolveInt(vaultConfig.getMaxRetries(), commonMaxRetries, DEFAULT_MAX_RETRIES);
            long initialRetryDelayMillis = resolveLong(vaultConfig.getInitialRetryDelayMillis(),
                    commonInitialRetryDelayMillis, DEFAULT_INITIAL_RETRY_DELAY_MILLIS);
            long maxRetryDelayMillis = resolveLong(vaultConfig.getMaxRetryDelayMillis(),
                    commonMaxRetryDelayMillis, DEFAULT_MAX_RETRY_DELAY_MILLIS);
            // Per-attempt timeouts: null => leave OkHttp's built-in default (backward compatible).
            Integer connectTimeout = resolveNullableInt(vaultConfig.getConnectTimeout(), commonConnectTimeout);
            Integer readTimeout = resolveNullableInt(vaultConfig.getReadTimeout(), commonReadTimeout);
            Integer writeTimeout = resolveNullableInt(vaultConfig.getWriteTimeout(), commonWriteTimeout);

            // Negative timeout/retry values reach here straight from public config setters with
            // no validation of their own; our own SkyflowRetryInterceptor throws IllegalArgumentException
            // and OkHttp's own Builder throws IllegalStateException for those — translate both (and
            // anything else unexpected from this construction) to SkyflowException so every failure
            // mode from this SDK is a SkyflowException, never a raw one.
            try {
                OkHttpClient.Builder httpBuilder = new OkHttpClient.Builder()
                        .connectionPool(new ConnectionPool(100, 1, TimeUnit.MINUTES))
                        // Overall ceiling; bounds the whole call including retries.
                        .callTimeout(timeoutSeconds, TimeUnit.SECONDS)
                        // OUTER: retries. Must wrap the auth interceptor so each attempt re-reads the
                        // (possibly refreshed) bearer token rather than replaying a stale one.
                        .addInterceptor(new SkyflowRetryInterceptor(maxRetries, initialRetryDelayMillis, maxRetryDelayMillis))
                        // INNER: auth, shared with skyvault. Attaches the token and, on a 401 for an
                        // expired SDK-generated token, regenerates once and resends once.
                        .addInterceptor(authInterceptor(this::getToken))
                        // INNERMOST: turns blank or non-JSON 2xx bodies from query, getTokens,
                        // uploadFiles and deleteFiles into an empty response or a proper error.
                        .addInterceptor(new SuccessBodyInterceptor());
                if (connectTimeout != null) {
                    httpBuilder.connectTimeout(connectTimeout, TimeUnit.SECONDS);
                }
                if (readTimeout != null) {
                    httpBuilder.readTimeout(readTimeout, TimeUnit.SECONDS);
                }
                if (writeTimeout != null) {
                    httpBuilder.writeTimeout(writeTimeout, TimeUnit.SECONDS);
                }
                sharedHttpClient = httpBuilder.build();
            } catch (RuntimeException e) {
                throw new SkyflowException(e);
            }
            apiClientBuilder.httpClient(sharedHttpClient);
        }
    }

}
