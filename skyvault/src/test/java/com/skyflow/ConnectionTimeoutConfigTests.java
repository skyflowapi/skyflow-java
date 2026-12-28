package com.skyflow;

import com.skyflow.config.ConnectionConfig;
import com.skyflow.config.Credentials;
import com.skyflow.errors.ErrorCode;
import com.skyflow.errors.ErrorMessage;
import com.skyflow.errors.SkyflowException;
import com.skyflow.utils.Constants;
import com.skyflow.utils.Utils;
import com.skyflow.utils.validations.Validations;
import org.junit.Assert;
import org.junit.Test;

/** Optional connectTimeout and readTimeout on ConnectionConfig: defaults, validation and updates. */
public class ConnectionTimeoutConfigTests {

    private static final String API_KEY = "sky-ab123-abcd1234cdef1234abcd4321cdef4321"; // gitleaks:allow
    private static final int MAX = Constants.HttpUtilityExtra.MAX_CONNECTION_TIMEOUT_SECONDS;

    private static ConnectionConfig config(Integer connectTimeout, Integer readTimeout) {
        Credentials credentials = new Credentials();
        credentials.setApiKey(API_KEY);
        ConnectionConfig config = new ConnectionConfig();
        config.setConnectionId("conn1");
        config.setConnectionUrl("https://conn.example.com/api");
        config.setCredentials(credentials);
        config.setConnectTimeout(connectTimeout);
        config.setReadTimeout(readTimeout);
        return config;
    }

    @Test
    public void timeoutsAreUnsetByDefault() {
        ConnectionConfig config = new ConnectionConfig();
        Assert.assertNull(config.getConnectTimeout());
        Assert.assertNull(config.getReadTimeout());
    }

    @Test
    public void unsetAndInRangeTimeoutsAreValid() throws Exception {
        Validations.validateConnectionConfig(config(null, null));
        Validations.validateConnectionConfig(config(1, MAX));
    }

    @Test
    public void zeroNegativeAndTooLargeTimeoutsAreRejected() {
        assertRejected(config(0, null), "connectTimeout");
        assertRejected(config(-5, null), "connectTimeout");
        assertRejected(config(MAX + 1, null), "connectTimeout");
        assertRejected(config(null, 0), "readTimeout");
        assertRejected(config(null, -1), "readTimeout");
        assertRejected(config(null, MAX + 1), "readTimeout");
    }

    private static void assertRejected(ConnectionConfig config, String name) {
        try {
            Validations.validateConnectionConfig(config);
            Assert.fail("expected SkyflowException for " + name);
        } catch (SkyflowException e) {
            Assert.assertEquals(ErrorCode.INVALID_INPUT.getCode(), e.getHttpCode());
            Assert.assertEquals(Utils.parameterizedString(ErrorMessage.InvalidConnectionTimeout.getMessage(),
                    name, String.valueOf(MAX)), e.getMessage());
        }
    }

    @Test
    public void anUpdateWithoutTimeoutsKeepsThePreviousOnes() throws Exception {
        Skyflow client = Skyflow.builder().addConnectionConfig(config(5, 7)).build();
        client.updateConnectionConfig(config(null, null));
        ConnectionConfig stored = client.getConnectionConfig("conn1");
        Assert.assertEquals(Integer.valueOf(5), stored.getConnectTimeout());
        Assert.assertEquals(Integer.valueOf(7), stored.getReadTimeout());
    }

    @Test
    public void anUpdateWithTimeoutsReplacesThem() throws Exception {
        Skyflow client = Skyflow.builder().addConnectionConfig(config(5, 7)).build();
        client.updateConnectionConfig(config(null, 30));
        ConnectionConfig stored = client.getConnectionConfig("conn1");
        Assert.assertEquals(Integer.valueOf(5), stored.getConnectTimeout());
        Assert.assertEquals(Integer.valueOf(30), stored.getReadTimeout());
    }

    @Test
    public void anUpdateWithOnlyAConnectTimeoutReplacesItAndKeepsTheReadTimeout() throws Exception {
        Skyflow client = Skyflow.builder().addConnectionConfig(config(5, 7)).build();
        client.updateConnectionConfig(config(12, null));
        ConnectionConfig stored = client.getConnectionConfig("conn1");
        Assert.assertEquals(Integer.valueOf(12), stored.getConnectTimeout());
        Assert.assertEquals(Integer.valueOf(7), stored.getReadTimeout());
    }

    @Test
    public void anInvalidTimeoutInAnUpdateIsRejected() throws Exception {
        Skyflow client = Skyflow.builder().addConnectionConfig(config(5, 7)).build();
        try {
            client.updateConnectionConfig(config(0, null));
            Assert.fail("expected SkyflowException");
        } catch (SkyflowException e) {
            Assert.assertEquals(ErrorCode.INVALID_INPUT.getCode(), e.getHttpCode());
        }
        Assert.assertEquals(Integer.valueOf(5), client.getConnectionConfig("conn1").getConnectTimeout());
    }
}
