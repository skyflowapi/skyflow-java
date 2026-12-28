package com.skyflow.utils;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;

public class HttpUtilityTimeoutTests {
    private MockWebServer server;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void connectionCallsUseASixtySecondConnectAndReadTimeout() throws Exception {
        final HttpURLConnection connection = Mockito.mock(HttpURLConnection.class);
        Mockito.when(connection.getResponseCode()).thenReturn(200);
        Mockito.when(connection.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));
        URL url = new URL(null, "https://connection.example/path", new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL u) {
                return connection;
            }
        });

        HttpUtility.sendRequest("GET", url, null, null);

        Mockito.verify(connection).setConnectTimeout(60_000);
        Mockito.verify(connection).setReadTimeout(60_000);
    }

    @Test
    public void connectAndReadTimeoutsAreSetSeparately() throws Exception {
        final HttpURLConnection connection = Mockito.mock(HttpURLConnection.class);
        Mockito.when(connection.getResponseCode()).thenReturn(200);
        Mockito.when(connection.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));
        URL url = new URL(null, "https://connection.example/path", new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL u) {
                return connection;
            }
        });

        HttpUtility.sendRequest("GET", url, null, null, 1_000, 2_000);

        Mockito.verify(connection).setConnectTimeout(1_000);
        Mockito.verify(connection).setReadTimeout(2_000);
    }

    @Test(timeout = 10_000)
    public void serverThatNeverRespondsFailsWithinTheTimeout() throws Exception {
        server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
        URL url = server.url("/connection").url();
        long started = System.nanoTime();
        try {
            HttpUtility.sendRequest("GET", url, null, null, 500, 500);
            Assert.fail("expected the call to time out");
        } catch (SocketTimeoutException expected) {
            long elapsedMillis = (System.nanoTime() - started) / 1_000_000;
            Assert.assertTrue("timed out after " + elapsedMillis + " ms", elapsedMillis < 5_000);
        }
    }
}
