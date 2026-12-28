package com.skyflow.utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class Constants extends BaseConstants {
    public static final String SDK_NAME = "Skyflow Java SDK";
    public static final String DEFAULT_SDK_VERSION = "v2";
    public static final String SDK_VERSION;
    public static final String SDK_PREFIX;
    public static final String SDK_METRIC_NAME_VERSION_PREFIX = "skyflow-java@";
    public static final String HTTPS_PROTOCOL = "https";
    public static final String ORDER_DESCENDING = "DESCENDING";
    public static final String ORDER_NONE = "NONE";
    public static final String CURLY_PLACEHOLDER = "{%s}";
    public static final String EMPTY_STRING = "";
    public static final String QUOTE = "\"";

    public static final class HttpUtilityExtra {
        public static final String SDK_GENERATED_PREFIX = "SDK-Generated-";
        /** Default connect and read timeout for connection calls. */
        public static final int CONNECTION_TIMEOUT_MILLIS = 60_000;
        public static final int DEFAULT_CONNECTION_TIMEOUT_SECONDS = CONNECTION_TIMEOUT_MILLIS / 1000;
        public static final int MAX_CONNECTION_TIMEOUT_SECONDS = Integer.MAX_VALUE / 1000;
        private HttpUtilityExtra() {}
    }

    static {
        String sdkVersion;
        // Use a static initializer block to read the properties file
        Properties properties = new Properties();
        try (InputStream input = Constants.class.getClassLoader().getResourceAsStream("sdk.properties")) {
            if (input == null) {
                sdkVersion = DEFAULT_SDK_VERSION;
            } else {
                properties.load(input);
                sdkVersion = properties.getProperty("sdk.version", DEFAULT_SDK_VERSION);
            }
        } catch (IOException ex) {
            sdkVersion = DEFAULT_SDK_VERSION;
        }
        SDK_VERSION = sdkVersion;
        SDK_PREFIX = SDK_NAME + " " + SDK_VERSION;
    }
}
