package com.skyflow.vault.controller;

import com.skyflow.config.ConnectionConfig;
import com.skyflow.config.Credentials;
import com.skyflow.enums.RequestMethod;
import com.skyflow.utils.HttpUtility;
import com.skyflow.vault.connection.InvokeConnectionRequest;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;
import org.powermock.modules.junit4.PowerMockRunner;

import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/** ConnectionController passes the connection's timeouts, or the 60 second default, to HttpUtility. */
@RunWith(PowerMockRunner.class)
@PrepareForTest({HttpUtility.class})
public class ConnectionTimeoutTests {

    private static final String API_KEY = "sky-ab123-abcd1234cdef1234abcd4321cdef4321"; // gitleaks:allow

    @Before
    public void setup() throws Exception {
        PowerMockito.mockStatic(HttpUtility.class);
        when(HttpUtility.sendRequest(anyString(), any(URL.class), any(), any(), anyInt(), anyInt())).thenReturn("{}");
        when(HttpUtility.getRequestID()).thenReturn("req-1");
    }

    private static ConnectionController controller(Integer connectTimeout, Integer readTimeout) {
        Credentials credentials = new Credentials();
        credentials.setApiKey(API_KEY);
        ConnectionConfig config = new ConnectionConfig();
        config.setConnectionId("conn1");
        config.setConnectionUrl("https://conn.example.com/api");
        config.setCredentials(credentials);
        config.setConnectTimeout(connectTimeout);
        config.setReadTimeout(readTimeout);
        return new ConnectionController(config, credentials);
    }

    private static void invoke(ConnectionController controller) throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("k", "v");
        controller.invoke(InvokeConnectionRequest.builder().method(RequestMethod.POST).requestBody(body).build());
    }

    @Test
    public void unsetTimeoutsUseTheSixtySecondDefault() throws Exception {
        invoke(controller(null, null));
        PowerMockito.verifyStatic(HttpUtility.class);
        HttpUtility.sendRequest(anyString(), any(URL.class), any(), any(), eq(60_000), eq(60_000));
    }

    @Test
    public void configuredTimeoutsArePassedInMilliseconds() throws Exception {
        invoke(controller(5, 120));
        PowerMockito.verifyStatic(HttpUtility.class);
        HttpUtility.sendRequest(anyString(), any(URL.class), any(), any(), eq(5_000), eq(120_000));
    }

    @Test
    public void eachTimeoutFallsBackOnItsOwn() throws Exception {
        invoke(controller(null, 2));
        PowerMockito.verifyStatic(HttpUtility.class);
        HttpUtility.sendRequest(anyString(), any(URL.class), any(), any(), eq(60_000), eq(2_000));
    }

    @Test
    public void timeoutMillisConvertsSecondsAndDefaults() {
        Assert.assertEquals(60_000, ConnectionController.timeoutMillis(null));
        Assert.assertEquals(1_000, ConnectionController.timeoutMillis(1));
    }
}
