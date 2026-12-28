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

    /** Connect timeout in seconds; 60 when unset. */
    public void setConnectTimeout(Integer connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Integer getReadTimeout() {
        return readTimeout;
    }

    /** Timeout in seconds for each read of the response; 60 when unset. */
    public void setReadTimeout(Integer readTimeout) {
        this.readTimeout = readTimeout;
    }

}
