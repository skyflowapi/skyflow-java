package com.skyflow.config;

public class ConnectionConfig {
    private String connectionId;
    private String connectionUrl;
    private Credentials credentials;
    private Integer connectTimeout;
    private Integer readTimeout;

    public ConnectionConfig() {
        this.connectionId = null;
        this.connectionUrl = null;
        this.credentials = null;
        this.connectTimeout = null;
        this.readTimeout = null;
    }

    public String getConnectionId() {
        return connectionId;
    }

    public void setConnectionId(String connectionId) {
        this.connectionId = connectionId;
    }

    public String getConnectionUrl() {
        return connectionUrl;
    }

    public void setConnectionUrl(String connectionUrl) {
        this.connectionUrl = connectionUrl;
    }

    public Credentials getCredentials() {
        return credentials;
    }

    public void setCredentials(Credentials credentials) {
        this.credentials = credentials;
    }

    public Integer getConnectTimeout() {
        return connectTimeout;
    }

    /**
     * Time in seconds to wait for a connection call to connect. Leave unset (null) for the
     * default of 60 seconds.
     */
    public void setConnectTimeout(Integer connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Integer getReadTimeout() {
        return readTimeout;
    }

    /**
     * Time in seconds to wait for each read of a connection call's response. It bounds the gap
     * between reads, not the whole call, so a response that keeps arriving can take longer. Leave
     * unset (null) for the default of 60 seconds.
     */
    public void setReadTimeout(Integer readTimeout) {
        this.readTimeout = readTimeout;
    }

}
