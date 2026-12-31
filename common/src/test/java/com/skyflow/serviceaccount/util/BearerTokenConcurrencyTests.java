package com.skyflow.serviceaccount.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.skyflow.utils.BaseConstants;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.ProxySelector;
import java.net.SocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Token requests for different credentials that run at the same time must each go to their own
 * credential's token host.
 */
public class BearerTokenConcurrencyTests {
    private static final String HOST_A = "token-a.test";
    private static final String HOST_B = "token-b.test";
    private static final int CREDENTIALS_PER_HOST = 4;
    private static final int TOKENS_PER_CREDENTIAL = 25;

    private MockWebServer serverA;
    private MockWebServer serverB;
    private final ConcurrentLinkedQueue<String> issuersAtA = new ConcurrentLinkedQueue<>();
    private final ConcurrentLinkedQueue<String> issuersAtB = new ConcurrentLinkedQueue<>();
    private ProxySelector originalProxySelector;

    @Before
    public void setUp() throws IOException {
        serverA = startServer(issuersAtA, "token-from-a");
        serverB = startServer(issuersAtB, "token-from-b");
        originalProxySelector = ProxySelector.getDefault();
        // Routes each token host to its own mock server, so the token URI's host alone decides
        // which server receives a request.
        final InetSocketAddress addressA = new InetSocketAddress(serverA.getHostName(), serverA.getPort());
        final InetSocketAddress addressB = new InetSocketAddress(serverB.getHostName(), serverB.getPort());
        ProxySelector.setDefault(new ProxySelector() {
            @Override
            public List<Proxy> select(URI uri) {
                if (HOST_A.equals(uri.getHost())) {
                    return Collections.singletonList(new Proxy(Proxy.Type.HTTP, addressA));
                }
                if (HOST_B.equals(uri.getHost())) {
                    return Collections.singletonList(new Proxy(Proxy.Type.HTTP, addressB));
                }
                return Collections.singletonList(Proxy.NO_PROXY);
            }

            @Override
            public void connectFailed(URI uri, SocketAddress sa, IOException ioe) {
            }
        });
    }

    @After
    public void tearDown() throws IOException {
        ProxySelector.setDefault(originalProxySelector);
        serverA.shutdown();
        serverB.shutdown();
    }

    @Test
    public void concurrentTokenRequestsGoOnlyToTheirOwnTokenHost() throws Exception {
        String keyPem = generatePkcs8PrivateKeyPem();
        List<Callable<Void>> tasks = new ArrayList<>();
        int workers = CREDENTIALS_PER_HOST * 2;
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < CREDENTIALS_PER_HOST; i++) {
            tasks.add(tokenTask(credentials("client-a-" + i, HOST_A, keyPem), "token-from-a", start));
            tasks.add(tokenTask(credentials("client-b-" + i, HOST_B, keyPem), "token-from-b", start));
        }
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (Callable<Void> task : tasks) {
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<Void> future : futures) {
                future.get(120, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        Assert.assertEquals(CREDENTIALS_PER_HOST * TOKENS_PER_CREDENTIAL, issuersAtA.size());
        Assert.assertEquals(CREDENTIALS_PER_HOST * TOKENS_PER_CREDENTIAL, issuersAtB.size());
        for (String issuer : issuersAtA) {
            Assert.assertTrue("token host A received an assertion from " + issuer, issuer.startsWith("client-a-"));
        }
        for (String issuer : issuersAtB) {
            Assert.assertTrue("token host B received an assertion from " + issuer, issuer.startsWith("client-b-"));
        }
    }

    private static Callable<Void> tokenTask(final String credentials, final String expectedToken,
                                            final CountDownLatch start) {
        return () -> {
            BearerToken token = BearerToken.builder().setCredentials(credentials).build();
            start.await();
            for (int i = 0; i < TOKENS_PER_CREDENTIAL; i++) {
                Assert.assertEquals(expectedToken, token.getBearerToken());
            }
            return null;
        };
    }

    private static MockWebServer startServer(final ConcurrentLinkedQueue<String> issuers, final String accessToken)
            throws IOException {
        MockWebServer server = new MockWebServer();
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
                issuers.add(issuerOf(body.get("assertion").getAsString()));
                return new MockResponse()
                        .setHeader("Content-Type", "application/json")
                        .setBody("{\"accessToken\":\"" + accessToken + "\",\"tokenType\":\"Bearer\"}");
            }
        });
        server.start();
        return server;
    }

    private static String issuerOf(String jwt) {
        String payload = new String(Base64.getUrlDecoder().decode(jwt.split("\\.")[1]), StandardCharsets.UTF_8);
        return JsonParser.parseString(payload).getAsJsonObject().get("iss").getAsString();
    }

    private static String credentials(String clientId, String host, String keyPem) {
        JsonObject credentials = new JsonObject();
        credentials.addProperty("clientId", clientId);
        credentials.addProperty("keyId", "key-" + clientId);
        credentials.addProperty("tokenUri", "http://" + host + "/v1/auth/sa/oauth/token");
        credentials.addProperty("privateKey", keyPem);
        return credentials.toString();
    }

    private static String generatePkcs8PrivateKeyPem() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        String encoded = Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded());
        return BaseConstants.PKCS8_PRIVATE_HEADER + "\n" + encoded + "\n" + BaseConstants.PKCS8_PRIVATE_FOOTER;
    }
}
