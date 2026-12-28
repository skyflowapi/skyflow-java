package com.skyflow.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.skyflow.errors.SkyflowException;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class HttpUtility {

    private static final String LINE_FEED = "\r\n";
    private static String requestID;

    public static String getRequestID() {
        return requestID;
    }

    /**
     * Sends the request with {@link Constants.HttpUtilityExtra#CONNECTION_TIMEOUT_MILLIS} as both the
     * connect timeout and the timeout for each read.
     */
    public static String sendRequest(String method, URL url, JsonObject params, Map<String, String> headers) throws IOException, SkyflowException {
        return sendRequest(method, url, params, headers, Constants.HttpUtilityExtra.CONNECTION_TIMEOUT_MILLIS,
                Constants.HttpUtilityExtra.CONNECTION_TIMEOUT_MILLIS);
    }

    /**
     * Sends the request with the given connect timeout and timeout for each read, in milliseconds.
     * Both must be positive: zero would mean wait forever.
     */
    public static String sendRequest(String method, URL url, JsonObject params, Map<String, String> headers,
                                     int connectTimeoutMillis, int readTimeoutMillis)
            throws IOException, SkyflowException {

        HttpURLConnection connection = null;
        BufferedReader in = null;
        StringBuffer response = null;
        String boundary = String.valueOf(System.currentTimeMillis());

        try {
            connection = (HttpURLConnection) url.openConnection();
            connection.setConnectTimeout(connectTimeoutMillis);
            connection.setReadTimeout(readTimeoutMillis);
            connection.setRequestMethod(method);
            connection.setRequestProperty("Accept", "*/*");
            boolean hasContentType = headers != null && headers.containsKey("content-type");
            if (!hasContentType && params != null && !params.isEmpty()) {
                connection.setRequestProperty("content-type", "application/json");
            }

            if (headers != null && !headers.isEmpty()) {
                for (Map.Entry<String, String> entry : headers.entrySet())
                    connection.setRequestProperty(entry.getKey(), entry.getValue());

                // append dynamic boundary if content-type is multipart/form-data
                if (headers.containsKey("content-type")) {
                    if (Objects.equals(headers.get("content-type"), "multipart/form-data")) {
                        connection.setRequestProperty("content-type", "multipart/form-data; boundary=" + boundary);
                    }
                }
            }
            if (params != null && !params.isEmpty()) {
                connection.setDoOutput(true);
                try (DataOutputStream wr = new DataOutputStream(connection.getOutputStream())) {
                    byte[] input = null;
                    String requestContentType = connection.getRequestProperty("content-type");

                    if (requestContentType != null && requestContentType.contains("application/x-www-form-urlencoded")) {
                        input = formatJsonToFormEncodedString(params).getBytes(StandardCharsets.UTF_8);
                    } else if (requestContentType != null && requestContentType.contains("multipart/form-data")) {
                        input = formatJsonToMultiPartFormDataString(params, boundary).getBytes(StandardCharsets.UTF_8);
                    } else {
                        input = params.toString().getBytes(StandardCharsets.UTF_8);
                    }

                    wr.write(input, 0, input.length);
                    wr.flush();
                }
            }

            int httpCode = connection.getResponseCode();
            String requestID = connection.getHeaderField("x-request-id");
            if (requestID != null) {
                HttpUtility.requestID = requestID.split(",")[0];
            } else {
                HttpUtility.requestID = Constants.HttpUtilityExtra.SDK_GENERATED_PREFIX + UUID.randomUUID();
            }
            Map<String, List<String>> responseHeaders = connection.getHeaderFields();
            Reader streamReader;
            if (httpCode > 299) {
                if (connection.getErrorStream() != null)
                    streamReader = new InputStreamReader(connection.getErrorStream());
                else {
                    String description = appendRequestId("replace with description", requestID);
                    throw new SkyflowException(description);
                }
            } else {
                streamReader = new InputStreamReader(connection.getInputStream());
            }

            response = new StringBuffer();
            in = new BufferedReader(streamReader);
            String inputLine;
            while ((inputLine = in.readLine()) != null) {
                response.append(inputLine);
            }

            if (httpCode > 299) {
                throw new SkyflowException(httpCode, new Throwable(), responseHeaders, response.toString());
            }
        } finally {
            if (in != null) {
                in.close();
            }
            if (connection != null) {
                connection.disconnect();
            }
        }
        return response.toString();

    }

    public static String formatJsonToFormEncodedString(JsonObject requestBody) {
        StringBuilder formEncodeString = new StringBuilder();
        HashMap<String, String> jsonMap = convertJsonToMap(requestBody, "");

        for (Map.Entry<String, String> currentEntry : jsonMap.entrySet())
            formEncodeString.append(makeFormEncodeKeyValuePair(currentEntry.getKey(), currentEntry.getValue()));

        return formEncodeString.length() == 0 ? "" : formEncodeString.substring(0, formEncodeString.length() - 1);
    }

    public static String formatJsonToMultiPartFormDataString(JsonObject requestBody, String boundary) {
        StringBuilder formEncodeString = new StringBuilder();
        HashMap<String, String> jsonMap = convertJsonToMap(requestBody, "");

        for (Map.Entry<String, String> currentEntry : jsonMap.entrySet())
            formEncodeString.append(makeFormDataKeyValuePair(currentEntry.getKey(), currentEntry.getValue(), boundary));

        formEncodeString.append(LINE_FEED);
        formEncodeString.append("--").append(boundary).append("--").append(LINE_FEED);

        return formEncodeString.toString();
    }

    private static HashMap<String, String> convertJsonToMap(JsonObject json, String rootKey) {
        HashMap<String, String> currentMap = new HashMap<>();
        Map<String, JsonElement> jsonMap = json.asMap();
        for (String key : jsonMap.keySet()) {
            JsonElement currentValue = jsonMap.get(key);
            String currentKey = !rootKey.isEmpty() ? rootKey + '[' + key + ']' : rootKey + key;
            if (currentValue.isJsonObject()) {
                currentMap.putAll(convertJsonToMap((JsonObject) currentValue, currentKey));
            } else {
                currentMap.put(currentKey, currentValue.getAsString());
            }
        }
        return currentMap;
    }

    private static String makeFormDataKeyValuePair(String key, String value, String boundary) {
        StringBuilder formDataTextField = new StringBuilder();
        formDataTextField.append("--").append(boundary).append(LINE_FEED);
        formDataTextField.append("Content-Disposition: form-data; name=\"").append(key).append("\"").append(LINE_FEED);
        formDataTextField.append(LINE_FEED);
        formDataTextField.append(value).append(LINE_FEED);

        return formDataTextField.toString();
    }

    public static String appendRequestId(String message, String requestId) {
        if (requestId != null && !requestId.isEmpty()) {
            message = message + " - requestId: " + requestId;
        }
        return message;
    }

    private static String makeFormEncodeKeyValuePair(String key, String value) {
        try {
            String encodedKey = URLEncoder.encode(key, StandardCharsets.UTF_8.toString());
            String encodedValue = URLEncoder.encode(value, StandardCharsets.UTF_8.toString());
            return encodedKey + "=" + encodedValue + "&";
        } catch (Exception e) {
            return key + "=" + value + "&";
        }
    }

}
