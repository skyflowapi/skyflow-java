# Skyflow Java

> **This SDK brings flexible auth, multi-vault support, builder patterns, native data types, and rich error diagnostics.**
>
> Meant for **Privacy DB** vaults.
>
> Migrating from v1? See the **[Migration Guide](../docs/migrate_to_v2.md)** for step-by-step instructions. V1 is in maintenance mode and reached End of Life on October 31, 2026.
>
> Using the Detect methods that this SDK replaced (`deidentifyText`, `reidentifyText`, `getDetectRun`)? See **[Migrate to the new Detect methods](../docs/migrate_detect.md)**.

The Skyflow Java SDK is designed to help with integrating Skyflow into a Java backend.

[![CI](https://img.shields.io/static/v1?label=CI&message=passing&color=green?style=plastic&logo=github)](https://github.com/skyflowapi/skyflow-java/actions)
[![GitHub release](https://img.shields.io/github/v/release/skyflowapi/skyflow-java.svg)](https://mvnrepository.com/artifact/com.skyflow/skyflow-java)
[![License](https://img.shields.io/github/license/skyflowapi/skyflow-java)](https://github.com/skyflowapi/skyflow-java/blob/main/LICENSE)

# Table of Contents

- [Table of Contents](#table-of-contents)
- [Overview](#overview)
- [Install](#install)
  - [Requirements](#requirements)
  - [Configuration](#configuration)
    - [Gradle users](#gradle-users)
    - [Maven users](#maven-users)
- [API Reference](../docs/api_reference.md)
- [Migration from v1 to v2](../docs/migrate_to_v2.md)
- [Migrate to the new Detect methods](../docs/migrate_detect.md)
- [Quickstart](#quickstart)
  - [Authenticate](#authenticate)
  - [Initialize the client](#initialize-the-client)
  - [Insert data into the vault](#insert-data-into-the-vault)
- [Vault](#vault)
  - [VaultController](#vaultcontroller)
  - [Insert data into the vault](#insert-data-into-the-vault-1)
  - [Detokenize](#detokenize)
    - [DetokenizeRecordResponse](#detokenizerecordresponse)
  - [Tokenize](#tokenize)
  - [Get](#get)
    - [Get by skyflow IDS](#get-by-skyflow-ids)
    - [Get tokens](#get-tokens)
    - [Get by column name and column values](#get-by-column-name-and-column-values)
    - [Redaction types](#redaction-types)
  - [Update](#update)
  - [Delete](#delete)
  - [Query](#query)
  - [Upload File](#upload-file)

- [Detect](#detect)
  - [Deidentify string](#deidentify-string)
  - [Deidentify file](#deidentify-file)
  - [Reidentify string](#reidentify-string)
  - [Reidentify file](#reidentify-file)
  - [Get run](#get-run)
  - [Check guardrails](#check-guardrails)
- [Connections](#connections)
  - [ConnectionController](#connectioncontroller)
  - [Invoke a connection](#invoke-a-connection)
- [Client Management](#client-management)
- [Authenticate with bearer tokens](#authenticate-with-bearer-tokens)
  - [Generate a bearer token](#generate-a-bearer-token)
  - [Generate bearer tokens with context](#generate-bearer-tokens-with-context)
  - [Generate scoped bearer tokens](#generate-scoped-bearer-tokens)
  - [Generate signed data tokens](#generate-signed-data-tokens)
  - [Bearer token expiry edge case](#bearer-token-expiry-edge-case)
- [Error Handling](#error-handling)
  - [Catching SkyflowException](#catching-skyflowexception)
  - [SkyflowException properties](#skyflowexception-properties)
- [Logging](#logging)
- [Reporting a Vulnerability](#reporting-a-vulnerability)

# Overview

- Authenticate using a Skyflow service account and generate bearer tokens for secure access.
- Perform Vault API operations such as inserting, retrieving, and tokenizing sensitive data with ease.
- Invoke connections to third-party APIs without directly handling sensitive data, ensuring compliance and data protection.

> [!TIP]
> Looking for the full list of request builder methods, response getters, enums, helper class APIs, and service-account utilities? See the **[API Reference](../docs/api_reference.md)**.

# Install

## Requirements

- Java 8 and above (tested with Java 8)

## Configuration

---

### Gradle users

Add this dependency to your project's `build.gradle` file:

```
implementation 'com.skyflow:skyflow-java:2.2.0'
```

### Maven users

Add this dependency to your project's `pom.xml` file:

```xml
<dependency>
    <groupId>com.skyflow</groupId>
    <artifactId>skyflow-java</artifactId>
    <version>2.2.0</version>
</dependency>
```

---

# Migrate from v1 to v2

Upgrading from v1? See the dedicated migration guide: **[../docs/migrate_to_v2.md](../docs/migrate_to_v2.md)**

Already on v2 and using `deidentifyText`, `reidentifyText`, `deidentifyFile` or `getDetectRun`? Those are replaced by the [Detect](#detect) methods in 2.2.0; see **[Migrate to the new Detect methods](../docs/migrate_detect.md)**.

# Quickstart

Get started quickly with the essential steps: authenticate, initialize the client, and perform a basic vault operation. This section provides a minimal setup to help you integrate the SDK efficiently.

### Authenticate

You can use an API key to authenticate and authorize requests to an API. For authenticating via bearer tokens and different supported bearer token types, refer to the [Authenticate with bearer tokens](#authenticate-with-bearer-tokens) section.

```java
// create a new credentials object
Credentials credentials = new Credentials();
credentials.setApiKey("<API_KEY>"); // add your API key in credentials
```

### Initialize the client

To get started, you must first initialize the skyflow client. While initializing the skyflow client, you can specify different types of credentials.

1. **API keys**  
   A unique identifier used to authenticate and authorize requests to an API.

2. **Bearer tokens**  
   A temporary access token used to authenticate API requests, typically included in the Authorization header.

3. **Service account credentials file path**  
   The file path pointing to a JSON file containing credentials for a service account, used for secure API access.

4. **Service account credentials string (JSON formatted)**  
   A JSON-formatted string containing service account credentials, often used as an alternative to a file for programmatic authentication.

Note: Only one type of credential can be used at a time. If multiple credentials are provided, the last one added will take precedence.

```java
import com.skyflow.Skyflow;
import com.skyflow.config.Credentials;
import com.skyflow.config.VaultConfig;
import com.skyflow.enums.Env;
import com.skyflow.enums.LogLevel;
import com.skyflow.errors.SkyflowException;

/**
 * Example program to initialize the Skyflow client with various configurations.
 * The Skyflow client facilitates secure interactions with the Skyflow vault,
 * such as securely managing sensitive data.
 */
public class InitSkyflowClient {
    public static void main(String[] args) throws SkyflowException {
        // Step 1: Define the primary credentials for authentication.
        // Note: Only one type of credential can be used at a time. You can choose between:
        // - API key
        // - Bearer token
        // - A credentials string (JSON-formatted)
        // - A file path to a credentials file.

        // Initialize primary credentials using a Bearer token for authentication.
        Credentials primaryCredentials = new Credentials();
        primaryCredentials.setToken("<BEARER_TOKEN>"); // Replace <BEARER_TOKEN> with your actual authentication token.

        // Step 2: Configure the primary vault details.
        // VaultConfig stores all necessary details to connect to a specific Skyflow vault.
        VaultConfig primaryConfig = new VaultConfig();
        primaryConfig.setVaultId("<PRIMARY_VAULT_ID>"); // Replace with your primary vault's ID.
        primaryConfig.setClusterId("<CLUSTER_ID>");     // Replace with the cluster ID (part of the vault URL, e.g., https://{clusterId}.vault.skyflowapis.com).
        primaryConfig.setEnv(Env.PROD);                 // Set the environment (PROD, SANDBOX, STAGE, DEV).
        primaryConfig.setCredentials(primaryCredentials); // Attach the primary credentials to this vault configuration.

        // Step 3: Create credentials as a JSON object (if a Bearer Token is not provided).
        // Demonstrates an alternate approach to authenticate with Skyflow using a credentials object.
        JsonObject credentialsObject = new JsonObject();
        credentialsObject.addProperty("clientId", "<YOUR_CLIENT_ID>");        // Replace with your Client ID.
        credentialsObject.addProperty("clientName", "<YOUR_CLIENT_NAME>");   // Replace with your Client Name.
        credentialsObject.addProperty("tokenUri", "<YOUR_TOKEN_URI>");       // Replace with the Token URI.
        credentialsObject.addProperty("keyId", "<YOUR_KEY_ID>");             // Replace with your Key ID.
        credentialsObject.addProperty("privateKey", "<YOUR_PRIVATE_KEY>");   // Replace with your Private Key.

        // Step 4: Convert the JSON object to a string and use it as credentials.
        // This approach allows the use of dynamically generated or pre-configured credentials.
        Credentials skyflowCredentials = new Credentials();
        skyflowCredentials.setCredentialsString(credentialsObject.toString()); // Converts JSON object to string for use as credentials.

        // Step 5: Define secondary credentials (API key-based authentication as an example).
        // Demonstrates a different type of authentication mechanism for Skyflow vaults.
        Credentials secondaryCredentials = new Credentials();
        secondaryCredentials.setApiKey("<API_KEY>"); // Replace with your API Key for authentication.

        // Step 6: Configure the secondary vault details.
        // A secondary vault configuration can be used for operations involving multiple vaults.
        VaultConfig secondaryConfig = new VaultConfig();
        secondaryConfig.setVaultId("<SECONDARY_VAULT_ID>"); // Replace with your secondary vault's ID.
        secondaryConfig.setClusterId("<CLUSTER_ID>");       // Replace with the corresponding cluster ID.
        secondaryConfig.setEnv(Env.SANDBOX);                 // Set the environment for this vault.
        secondaryConfig.setCredentials(secondaryCredentials); // Attach the secondary credentials to this configuration.

        // Step 7: Define tertiary credentials using a path to a credentials JSON file.
        // This method demonstrates an alternative authentication method.
        Credentials tertiaryCredentials = new Credentials();
        tertiaryCredentials.setPath("<PATH_TO_YOUR_CREDENTIALS_JSON_FILE>"); // Replace with the path to your credentials file.

        // Step 8: Configure the tertiary vault details.
        VaultConfig tertiaryConfig = new VaultConfig();
        tertiaryConfig.setVaultId("<TERTIARY_VAULT_ID>");   // Replace with the tertiary vault ID.
        tertiaryConfig.setClusterId("<CLUSTER_ID>");        // Replace with the corresponding cluster ID.
        tertiaryConfig.setEnv(Env.STAGE);                    // Set the environment for this vault.
        tertiaryConfig.setCredentials(tertiaryCredentials);  // Attach the tertiary credentials.

        // Step 9: Build and initialize the Skyflow client.
        // Skyflow client is configured with multiple vaults and credentials.
        Skyflow skyflowClient = Skyflow.builder()
                .setLogLevel(LogLevel.INFO)                  // Set log level for debugging or monitoring purposes.
                .addVaultConfig(primaryConfig)               // Add the primary vault configuration.
                .addVaultConfig(secondaryConfig)             // Add the secondary vault configuration.
                .addVaultConfig(tertiaryConfig)              // Add the tertiary vault configuration.
                .addSkyflowCredentials(skyflowCredentials)   // Add JSON-formatted credentials if applicable.
                .build();

        // The Skyflow client is now fully initialized.
        // Use the `skyflowClient` object to perform secure operations such as:
        // - Inserting data
        // - Retrieving data
        // - Deleting data
        // within the configured Skyflow vaults.
    }
}
```

Notes:

- If both Skyflow common credentials and individual credentials at the configuration level are specified, the individual credentials at the configuration level will take precedence.
- If neither Skyflow common credentials nor individual configuration-level credentials are provided, the SDK attempts to retrieve credentials from the `SKYFLOW_CREDENTIALS` environment variable.
- All Vault operations require a client instance.
- `Credentials.setContext()` accepts either a `String` or a `Map<String, Object>` for context-aware authorization. See [Generate bearer tokens with context](#generate-bearer-tokens-with-context) for full usage.

### Insert data into the vault

To insert data into your vault, use the `insert` method. The `InsertRequest` class creates an insert request, which includes the values to be inserted as a list of records. Below is a simple example to get started. For advanced options, check out [Insert data into the vault](#insert-data-into-the-vault-1) section.

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.InsertRequest;
import com.skyflow.vault.data.InsertResponse;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * This example demonstrates how to insert sensitive data (e.g., card information) into a Skyflow vault using the Skyflow client.
 *
 * 1. Initializes the Skyflow client.
 * 2. Prepares a record with sensitive data (e.g., card number and cardholder name).
 * 3. Creates an insert request for inserting the data into the Skyflow vault.
 * 4. Prints the response of the insert operation.
 */
public class InsertExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize data to be inserted into the Skyflow vault
            ArrayList<HashMap<String, Object>> insertData = new ArrayList<>();

            // Create a HashMap for a single record with card number and cardholder name as fields
            HashMap<String, Object> insertRecord = new HashMap<>();
            insertRecord.put("card_number", "4111111111111111"); // Replace with actual card number (sensitive data)
            insertRecord.put("cardholder_name", "john doe");     // Replace with actual cardholder name (sensitive data)

            // Add the created record to the list of data to be inserted
            insertData.add(insertRecord);

            // Step 2: Build the InsertRequest object with the table name and data to insert
            InsertRequest insertRequest = InsertRequest.builder()
                    .table("table1")                  // Specify the table in the vault where the data will be inserted
                    .values(insertData)               // Attach the data (records) to be inserted
                    .returnTokens(true)               // Specify if tokens should be returned upon successful insertion
                    .build();                         // Build the insert request object

            // Step 3: Perform the insert operation using the Skyflow client
            InsertResponse insertResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").insert(insertRequest);
            // Replace the vault ID "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 4: Print the response from the insert operation
            System.out.println(insertResponse);
        } catch (SkyflowException e) {
            // Step 5: Handle any exceptions that may occur during the insert operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the stack trace for debugging purposes
        }
    }
}
```

Skyflow returns tokens for the record that was just inserted.

```json
{
  "insertedFields": [
    {
      "card_number": "5484-7829-1702-9110",
      "requestIndex": "0",
      "skyflowId": "9fac9201-7b8a-4446-93f8-5244e1213bd1",
      "cardholder_name": "b2308e2a-c1f5-469b-97b7-1f193159399b"
    }
  ],
  "errors": []
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

# Vault

The [Vault](https://github.com/skyflowapi/skyflow-java/tree/main/samples/src/main/java/com/example/vault) module performs operations on the vault, including inserting records, detokenizing tokens, and retrieving tokens associated with a `skyflow_id`.

## VaultController

`VaultController` is the class returned by `skyflowClient.vault()` and `skyflowClient.vault(vaultId)`. All vault operations are called on this object.

```java
// Uses the default (first configured) vault
VaultController vault = skyflowClient.vault();

// Uses a specific vault by ID
VaultController vault = skyflowClient.vault("<VAULT_ID>");
```

**Methods:**

| Method | Parameters | Returns | Description |
|--------|-----------|---------|-------------|
| `insert(InsertRequest)` | [`InsertRequest`](../docs/api_reference.md#insertrequest) | [`InsertResponse`](../docs/api_reference.md#insertresponse) | Insert one or more records |
| `detokenize(DetokenizeRequest)` | [`DetokenizeRequest`](../docs/api_reference.md#detokenizerequest) | [`DetokenizeResponse`](../docs/api_reference.md#detokenizeresponse) | Detokenize tokens to their original values |
| `tokenize(TokenizeRequest)` | [`TokenizeRequest`](../docs/api_reference.md#tokenizerequest) | [`TokenizeResponse`](../docs/api_reference.md#tokenizeresponse) | Tokenize sensitive values |
| `get(GetRequest)` | [`GetRequest`](../docs/api_reference.md#getrequest) | [`GetResponse`](../docs/api_reference.md#getresponse) | Retrieve records by Skyflow ID or column value |
| `update(UpdateRequest)` | [`UpdateRequest`](../docs/api_reference.md#updaterequest) | [`UpdateResponse`](../docs/api_reference.md#updateresponse) | Update a record by Skyflow ID |
| `delete(DeleteRequest)` | [`DeleteRequest`](../docs/api_reference.md#deleterequest) | [`DeleteResponse`](../docs/api_reference.md#deleteresponse) | Delete records by Skyflow ID |
| `query(QueryRequest)` | [`QueryRequest`](../docs/api_reference.md#queryrequest) | [`QueryResponse`](../docs/api_reference.md#queryresponse) | Execute a SQL query |
| `uploadFile(FileUploadRequest)` | [`FileUploadRequest`](../docs/api_reference.md#fileuploadrequest) | [`FileUploadResponse`](../docs/api_reference.md#fileuploadresponse) | Upload a file to a vault column |

All methods throw `SkyflowException` on error.

## Insert data into the vault

Apart from using the `insert` method to insert data into your vault covered in [Quickstart](#quickstart), you can also specify options in [`InsertRequest`](../docs/api_reference.md#insertrequest), such as returning tokenized data, upserting records, or continuing the operation in case of errors. Returns an [`InsertResponse`](../docs/api_reference.md#insertresponse).

### Construct an insert request

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.InsertRequest;
import com.skyflow.vault.data.InsertResponse;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * Example program to demonstrate inserting data into a Skyflow vault, along with corresponding InsertRequest schema.
 *
 */
public class InsertSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Prepare the data to be inserted into the Skyflow vault
            ArrayList<HashMap<String, Object>> insertData = new ArrayList<>();

            // Create the first record with field names and their respective values
            HashMap<String, Object> insertRecord1 = new HashMap<>();
            insertRecord1.put("<FIELD_NAME_1>", "<VALUE_1>"); // Replace with actual field name and value
            insertRecord1.put("<FIELD_NAME_2>", "<VALUE_2>"); // Replace with actual field name and value

            // Create the second record with field names and their respective values
            HashMap<String, Object> insertRecord2 = new HashMap<>();
            insertRecord2.put("<FIELD_NAME_1>", "<VALUE_1>"); // Replace with actual field name and value
            insertRecord2.put("<FIELD_NAME_2>", "<VALUE_2>"); // Replace with actual field name and value

            // Add the records to the list of data to be inserted
            insertData.add(insertRecord1);
            insertData.add(insertRecord2);

            // Step 2: Build an InsertRequest object with the table name and the data to insert
            InsertRequest insertRequest = InsertRequest.builder()
                    .table("<TABLE_NAME>") // Replace with the actual table name in your Skyflow vault
                    .values(insertData)   // Attach the data to be inserted
                    .build();

            // Step 3: Use the Skyflow client to perform the insert operation
            InsertResponse insertResponse = skyflowClient.vault("<VAULT_ID>").insert(insertRequest);
            // Replace <VAULT_ID> with your actual vault ID

            // Print the response from the insert operation
            System.out.println("Insert Response: " + insertResponse);
        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the insert operation
            System.out.println("Error occurred while inserting data: ");
            e.printStackTrace(); // Print the stack trace for debugging
        }
    }
}
```

### Insert call [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/InsertExample.java) with `continueOnError` option

The `continueOnError` flag is a boolean that determines whether insert operation should proceed despite encountering partial errors. Set to `true` to allow the process to continue even if some errors occur.

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.InsertRequest;
import com.skyflow.vault.data.InsertResponse;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * This example demonstrates how to insert multiple records into a Skyflow vault using the Skyflow client.
 *
 * 1. Initializes the Skyflow client.
 * 2. Prepares multiple records with sensitive data (e.g., card number and cardholder name).
 * 3. Creates an insert request with the records to insert into the Skyflow vault.
 * 4. Specifies options to continue on error and return tokens.
 * 5. Prints the response of the insert operation.
 */
public class InsertExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list to hold the data records to be inserted into the vault
            ArrayList<HashMap<String, Object>> insertData = new ArrayList<>();

            // Step 2: Create the first record with card number and cardholder name
            HashMap<String, Object> insertRecord1 = new HashMap<>();
            insertRecord1.put("card_number", "4111111111111111"); // Replace with actual card number (sensitive data)
            insertRecord1.put("cardholder_name", "john doe");     // Replace with actual cardholder name (sensitive data)

            // Step 3: Create the second record with card number and cardholder name
            HashMap<String, Object> insertRecord2 = new HashMap<>();
            insertRecord2.put("card_number", "4111111111111111"); // Ensure field name matches ("card_number")
            insertRecord2.put("cardholder_name", "jane doe");     // Replace with actual cardholder name (sensitive data)

            // Step 4: Add the records to the insertData list
            insertData.add(insertRecord1);
            insertData.add(insertRecord2);

            // Step 5: Build the InsertRequest object with the data records to insert
            InsertRequest insertRequest = InsertRequest.builder()
                    .table("table1")                      // Specify the table in the vault where data will be inserted
                    .values(insertData)                   // Attach the data records to be inserted
                    .returnTokens(true)                   // Specify if tokens should be returned upon successful insertion
                    .continueOnError(true)                // Specify to continue inserting records even if an error occurs for some records
                    .build();                             // Build the insert request object

            // Step 6: Perform the insert operation using the Skyflow client
            InsertResponse insertResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").insert(insertRequest);
            // Replace the vault ID "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 7: Print the response from the insert operation
            System.out.println(insertResponse);
        } catch (SkyflowException e) {
            // Step 8: Handle any exceptions that may occur during the insert operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the stack trace for debugging purposes
        }
    }
}
```

Sample response:

```json
{
  "insertedFields": [
    {
      "card_number": "5484-7829-1702-9110",
      "requestIndex": "0",
      "skyflowId": "9fac9201-7b8a-4446-93f8-5244e1213bd1",
      "cardholder_name": "b2308e2a-c1f5-469b-97b7-1f193159399b"
    }
  ],
  "errors": [
    {
      "requestIndex": "1",
      "error": "Insert failed. Column card_number is invalid. Specify a valid column."
    }
  ]
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

### Insert call example with `upsert` option

An upsert operation checks for a record based on a unique column's value. If a match exists, the record is updated; otherwise, a new record is inserted.

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.InsertRequest;
import com.skyflow.vault.data.InsertResponse;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * This example demonstrates how to insert or upsert a record into a Skyflow vault using the Skyflow client, with the option to return tokens.
 *
 * 1. Initializes the Skyflow client.
 * 2. Prepares a record to insert or upsert (e.g., cardholder name).
 * 3. Creates an insert request with the data to be inserted or upserted into the Skyflow vault.
 * 4. Specifies the field (cardholder_name) for upsert operations.
 * 5. Prints the response of the insert or upsert operation.
 */
public class UpsertExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list to hold the data records for the insert/upsert operation
            ArrayList<HashMap<String, Object>> upsertData = new ArrayList<>();

            // Step 2: Create a record with the field 'cardholder_name' to insert or upsert
            HashMap<String, Object> upsertRecord = new HashMap<>();
            upsertRecord.put("cardholder_name", "jane doe"); // Replace with the actual cardholder name

            // Step 3: Add the record to the upsertData list
            upsertData.add(upsertRecord);

            // Step 4: Build the InsertRequest object with the upsertData
            InsertRequest insertRequest = InsertRequest.builder()
                    .table("table1")                      // Specify the table in the vault where data will be inserted/upserted
                    .values(upsertData)                   // Attach the data records to be inserted/upserted
                    .returnTokens(true)                   // Specify if tokens should be returned upon successful operation
                    .upsert("cardholder_name")            // Specify the field to be used for upsert operations (e.g., cardholder_name)
                    .build();                             // Build the insert request object

            // Step 5: Perform the insert/upsert operation using the Skyflow client
            InsertResponse insertResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").insert(insertRequest);
            // Replace the vault ID "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 6: Print the response from the insert/upsert operation
            System.out.println(insertResponse);
        } catch (SkyflowException e) {
            // Step 7: Handle any exceptions that may occur during the insert/upsert operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the stack trace for debugging purposes
        }
    }
}
```

Skyflow returns tokens, with `upsert` support, for the record you just inserted.

```json
{
  "insertedFields": [
    {
      "skyflowId": "9fac9201-7b8a-4446-93f8-5244e1213bd1",
      "cardholder_name": "73ce45ce-20fd-490e-9310-c1d4f603ee83"
    }
  ],
  "errors": []
}
```

## Detokenize

To retrieve tokens from your vault, use the `detokenize` method. [`DetokenizeRequest`](../docs/api_reference.md#detokenizerequest) requires a list of detokenization data as input. Returns a [`DetokenizeResponse`](../docs/api_reference.md#detokenizeresponse).

### Construct a detokenize request

Each entry in the detokenize list is a [`DetokenizeData`](../docs/api_reference.md#detokenizedata) object pairing a token with its desired redaction type. See the [API Reference](../docs/api_reference.md#detokenizerequest) for all `DetokenizeRequest` builder options.

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.DetokenizeRequest;
import com.skyflow.vault.tokens.DetokenizeResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to detokenize sensitive data from tokens stored in a Skyflow vault, along with corresponding DetokenizeRequest schema.
 *
 */
public class DetokenizeSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of tokens to be detokenized (replace with actual tokens)
            ArrayList<DetokenizeData> detokenizeData1 = new ArrayList<>();
            DetokenizeData detokenizeDataRecord1 = new DetokenizeData("<YOUR_TOKEN_VALUE_1>", RedactionType.PLAIN_TEXT);   // Replace with a token to detokenize with PLAIN_TEXT redaction
            DetokenizeData detokenizeDataRecord2 = new DetokenizeData("<YOUR_TOKEN_VALUE_2>", RedactionType.PLAIN_TEXT); // Replace with another token to detokenize with PLAIN_TEXT redaction
            detokenizeData1.add(detokenizeDataRecord1);
            detokenizeData1.add(detokenizeDataRecord2);

            // Step 2: Create the DetokenizeRequest object with the tokens and redaction type
            DetokenizeRequest detokenizeRequest = DetokenizeRequest.builder()
                    .detokenizeData(detokenizeData1)        // Specify  detokenize data with specified redaction types
                    .continueOnError(true)                  // Continue even if one token cannot be detokenized
                    .build();                               // Build the detokenization request

            // Step 3: Call the Skyflow vault to detokenize the provided tokens
            DetokenizeResponse detokenizeResponse = skyflowClient.vault("<VAULT_ID>").detokenize(detokenizeRequest);
            // Replace <VAULT_ID> with your actual Skyflow vault ID

            // Step 4: Print the detokenization response, which contains the detokenized data
            System.out.println(detokenizeResponse);
        } catch (SkyflowException e) {
            // Step 5: Handle any errors that occur during the detokenization process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Notes:

- `redactionType` defaults to [`RedactionType.PLAIN_TEXT`](#redaction-types).
- `continueOnError` defaults to `true`.

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/DetokenizeExample.java) of a detokenize call:

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.DetokenizeRequest;
import com.skyflow.vault.tokens.DetokenizeResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to detokenize sensitive data from tokens stored in a Skyflow vault.
 *
 * 1. Initializes the Skyflow client.
 * 2. Creates a list of tokens (e.g., credit card tokens) that represent the sensitive data.
 * 3. Builds a detokenization request using the provided tokens and specifies how the redacted data should be returned.
 * 4. Calls the Skyflow vault to detokenize the tokens and retrieves the detokenized data.
 * 5. Prints the detokenization response, which contains the detokenized values or errors.
 */
public class DetokenizeExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of tokens to be detokenized (replace with actual token values)
            ArrayList<DetokenizeData> detokenizeData1 = new ArrayList<>();
            DetokenizeData detokenizeDataRecord1 = new DetokenizeData("9738-1683-0486-1480", RedactionType.PLAIN_TEXT);   // Replace with a token to detokenize with PLAIN_TEXT redaction
            DetokenizeData detokenizeDataRecord2 = new DetokenizeData("6184-6357-8409-6668", RedactionType.PLAIN_TEXT); // Replace with another token to detokenize with PLAIN_TEXT redaction
            detokenizeData1.add(detokenizeDataRecord1);
            detokenizeData1.add(detokenizeDataRecord2);

            // Step 2: Create the DetokenizeRequest object with the tokens and redaction type
            DetokenizeRequest detokenizeRequest = DetokenizeRequest.builder()
                    .detokenizeData(detokenizeData1)        // Specify  detokenize data with specified redaction types
                    .continueOnError(true)                  // Continue even if one token cannot be detokenized
                    .build();                               // Build the detokenization request

            // Step 3: Call the Skyflow vault to detokenize the provided tokens
            DetokenizeResponse detokenizeResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").detokenize(detokenizeRequest);
            // Replace "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 4: Print the detokenization response, which contains the detokenized data
            System.out.println(detokenizeResponse);
        } catch (SkyflowException e) {
            // Step 5: Handle any errors that occur during the detokenization process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
	"detokenizedFields": [{
		"token": "9738-1683-0486-1480",
		"value": "4111111111111115",
		"type": "STRING",
	}, {
		"token": "6184-6357-8409-6668",
		"value": "4111111111111119",
		"type": "STRING",
	}],
	"errors": []
}

```

### DetokenizeRecordResponse

`DetokenizeResponse.getDetokenizedFields()` and `DetokenizeResponse.getErrors()` each return a `List<DetokenizeRecordResponse>`. Use this class to read individual token results:

```java
DetokenizeResponse detokenizeResponse = skyflowClient.vault("<VAULT_ID>").detokenize(detokenizeRequest);

for (DetokenizeRecordResponse record : detokenizeResponse.getDetokenizedFields()) {
    System.out.println("Token  : " + record.getToken());
    System.out.println("Value  : " + record.getValue());
    System.out.println("Type   : " + record.getType());
    System.out.println("ReqID  : " + record.getRequestId());
}

for (DetokenizeRecordResponse err : detokenizeResponse.getErrors()) {
    System.out.println("Failed token : " + err.getToken());
    System.out.println("Error        : " + err.getError());
}
```

See [`DetokenizeRecordResponse`](../docs/api_reference.md#detokenizerecordresponse) in the API Reference for the full attribute list.

### An example of a detokenize call with `continueOnError` option:

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.DetokenizeRequest;
import com.skyflow.vault.tokens.DetokenizeResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to detokenize sensitive data (e.g., credit card numbers) from tokens in a Skyflow vault.
 *
 * 1. Initializes the Skyflow client.
 * 2. Creates a list of tokens (e.g., credit card tokens) to be detokenized.
 * 3. Builds a detokenization request with the tokens and specifies the redaction type for the detokenized data.
 * 4. Calls the Skyflow vault to detokenize the tokens and retrieves the detokenized data.
 * 5. Prints the detokenization response, which includes the detokenized values or errors.
 */
public class DetokenizeExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of tokens to be detokenized (replace with actual token values)
            // Step 1: Initialize a list of tokens to be detokenized (replace with actual token values)
            ArrayList<DetokenizeData> detokenizeData1 = new ArrayList<>();
            DetokenizeData detokenizeDataRecord1 = new DetokenizeData("9738-1683-0486-1480", RedactionType.PLAIN_TEXT);   // Replace with a token to detokenize with PLAIN_TEXT redaction
            DetokenizeData detokenizeDataRecord2 = new DetokenizeData("6184-6357-8409-6668", RedactionType.PLAIN_TEXT); // Replace with another token to detokenize with PLAIN_TEXT redaction
            DetokenizeData detokenizeDataRecord2 = new DetokenizeData("4914-9088-2814-384", RedactionType.PLAIN_TEXT); // Replace with another token to detokenize with PLAIN_TEXT redaction

            detokenizeData1.add(detokenizeDataRecord1);
            detokenizeData1.add(detokenizeDataRecord2);

            // Step 2: Create the DetokenizeRequest object with the tokens and redaction type
            DetokenizeRequest detokenizeRequest = DetokenizeRequest.builder()
                    .detokenizeData(detokenizeData1)        // Specify  detokenize data with specified redaction types
                    .continueOnError(true)                  // Continue even if one token cannot be detokenized
                    .build();                               // Build the detokenization request

            // Step 3: Call the Skyflow vault to detokenize the provided tokens
            DetokenizeResponse detokenizeResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").detokenize(detokenizeRequest);
            // Replace "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 4: Print the detokenization response, which contains the detokenized data or errors
            System.out.println(detokenizeResponse);
        } catch (SkyflowException e) {
            // Step 5: Handle any errors that occur during the detokenization process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
	"detokenizedFields": [{
		"token": "9738-1683-0486-1480",
		"value": "4111111111111115",
		"type": "STRING",
	}, {
		"token": "6184-6357-8409-6668",
		"value": "4111111111111119",
		"type": "STRING",
	}],
	"errors": [{
		"token": "4914-9088-2814-384",
		"error": "Token Not Found",
	}]
}
```

## Tokenize

Tokenization replaces sensitive data with unique identifier tokens. This approach protects sensitive information by securely storing the original data while allowing the use of tokens within your application.

To tokenize data, use the `tokenize` method. [`TokenizeRequest`](../docs/api_reference.md#tokenizerequest) accepts a list of [`ColumnValue`](../docs/api_reference.md#columnvalue) objects. Returns a [`TokenizeResponse`](../docs/api_reference.md#tokenizeresponse).

### Construct a tokenize request

Each entry in the tokenize list is a [`ColumnValue`](../docs/api_reference.md#columnvalue) object pairing a value with its column group. See the [API Reference](../docs/api_reference.md#tokenizerequest) for all `TokenizeRequest` builder options.

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.ColumnValue;
import com.skyflow.vault.tokens.TokenizeRequest;
import com.skyflow.vault.tokens.TokenizeResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to tokenize sensitive data (e.g., credit card information) using the Skyflow client, along with corresponding TokenizeRequest schema.
 *
 */
public class TokenizeSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of column values to be tokenized (replace with actual sensitive data)
            ArrayList<ColumnValue> columnValues = new ArrayList<>();

            // Step 2: Create column values for each sensitive data field (e.g., card number and cardholder name)
            ColumnValue columnValue1 = ColumnValue.builder().value("<VALUE>").columnGroup("<COLUMN_GROUP>").build(); // Replace <VALUE> and <COLUMN_GROUP> with actual data
            ColumnValue columnValue2 = ColumnValue.builder().value("<VALUE>").columnGroup("<COLUMN_GROUP>").build(); // Replace <VALUE> and <COLUMN_GROUP> with actual data

            // Add the created column values to the list
            columnValues.add(columnValue1);
            columnValues.add(columnValue2);

            // Step 3: Build the TokenizeRequest with the column values
            TokenizeRequest tokenizeRequest = TokenizeRequest.builder().values(columnValues).build();

            // Step 4: Call the Skyflow vault to tokenize the sensitive data
            TokenizeResponse tokenizeResponse = skyflowClient.vault("<VAULT_ID>").tokenize(tokenizeRequest);
            // Replace <VAULT_ID> with your actual Skyflow vault ID

            // Step 5: Print the tokenization response, which contains the generated tokens or errors
            System.out.println(tokenizeResponse);
        } catch (SkyflowException e) {
            // Step 6: Handle any errors that occur during the tokenization process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/TokenizeExample.java) of Tokenize call:

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.ColumnValue;
import com.skyflow.vault.tokens.TokenizeRequest;
import com.skyflow.vault.tokens.TokenizeResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to tokenize sensitive data (e.g., credit card information) using the Skyflow client.
 *
 * 1. Initializes the Skyflow client.
 * 2. Creates a column value for sensitive data (e.g., credit card number).
 * 3. Builds a tokenize request with the column value to be tokenized.
 * 4. Sends the request to the Skyflow vault for tokenization.
 * 5. Prints the tokenization response, which includes the token or errors.
 */
public class TokenizeExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of column values to be tokenized (replace with actual sensitive data)
            ArrayList<ColumnValue> columnValues = new ArrayList<>();

            // Step 2: Create a column value for the sensitive data (e.g., card number with its column group)
            ColumnValue columnValue = ColumnValue.builder()
                    .value("4111111111111111") // Replace with the actual sensitive data (e.g., card number)
                    .columnGroup("card_number_cg") // Replace with the actual column group name
                    .build();

            // Add the created column value to the list
            columnValues.add(columnValue);

            // Step 3: Build the TokenizeRequest with the column value
            TokenizeRequest tokenizeRequest = TokenizeRequest.builder().values(columnValues).build();

            // Step 4: Call the Skyflow vault to tokenize the sensitive data
            TokenizeResponse tokenizeResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").tokenize(tokenizeRequest);
            // Replace "9f27764a10f7946fe56b3258e117" with your actual Skyflow vault ID

            // Step 5: Print the tokenization response, which contains the generated token or any errors
            System.out.println(tokenizeResponse);
        } catch (SkyflowException e) {
            // Step 6: Handle any errors that occur during the tokenization process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
	"tokens": [5479-4229-4622-1393]
}
```

## Get

To retrieve data using Skyflow IDs or unique column values, use the `get` method. [`GetRequest`](../docs/api_reference.md#getrequest) accepts parameters such as table name, redaction type, Skyflow IDs, column names, and column values. `ids` and `columnName`/`columnValues` are mutually exclusive. Returns a [`GetResponse`](../docs/api_reference.md#getresponse).

### Construct a get request

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.GetRequest;
import com.skyflow.vault.data.GetResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to retrieve data from the Skyflow vault using different methods, along with corresponding GetRequest schema.
 *
 */
public class GetSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of Skyflow IDs to retrieve records (replace with actual Skyflow IDs)
            ArrayList<String> ids = new ArrayList<>();
            ids.add("<SKYFLOW_ID_1>"); // Replace with actual Skyflow ID
            ids.add("<SKYFLOW_ID_2>"); // Replace with actual Skyflow ID

            // Step 2: Create a GetRequest to retrieve records by Skyflow ID without returning tokens
            GetRequest getByIdRequest = GetRequest.builder()
                    .ids(ids)
                    .table("<TABLE_NAME>") // Replace with the actual table name
                    .returnTokens(false) // Set to false to avoid returning tokens
                    .redactionType(RedactionType.PLAIN_TEXT) // Redact data as plain text
                    .build();

            // Send the request to the Skyflow vault and retrieve the records
            GetResponse getByIdResponse = skyflowClient.vault("<VAULT_ID>").get(getByIdRequest); // Replace with actual Vault ID
            System.out.println(getByIdResponse);

            // Step 3: Create another GetRequest to retrieve records by Skyflow ID with tokenized values
            GetRequest getTokensRequest = GetRequest.builder()
                    .ids(ids)
                    .table("<TABLE_NAME>") // Replace with the actual table name
                    .returnTokens(true) // Set to true to return tokenized values
                    .build();

            // Send the request to the Skyflow vault and retrieve the tokenized records
            GetResponse getTokensResponse = skyflowClient.vault("<VAULT_ID>").get(getTokensRequest); // Replace with actual Vault ID
            System.out.println(getTokensResponse);

            // Step 4: Create a GetRequest to retrieve records based on specific column values
            ArrayList<String> columnValues = new ArrayList<>();
            columnValues.add("<COLUMN_VALUE_1>"); // Replace with the actual column value
            columnValues.add("<COLUMN_VALUE_2>"); // Replace with the actual column value

            GetRequest getByColumnRequest = GetRequest.builder()
                    .table("<TABLE_NAME>") // Replace with the actual table name
                    .columnName("<COLUMN_NAME>") // Replace with the column name
                    .columnValues(columnValues) // Add the list of column values to filter by
                    .redactionType(RedactionType.PLAIN_TEXT) // Redact data as plain text
                    .build();

            // Send the request to the Skyflow vault and retrieve the records filtered by column values
            GetResponse getByColumnResponse = skyflowClient.vault("<VAULT_ID>").get(getByColumnRequest); // Replace with actual Vault ID
            System.out.println(getByColumnResponse);
        } catch (SkyflowException e) {
            // Step 5: Handle any errors that occur during the retrieval process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

### Get by skyflow IDs

Retrieve specific records using `skyflow_ids`. Ideal for fetching exact records when IDs are known.

#### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/GetExample.java) of a get call to retrieve data using Redaction type:

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.GetRequest;
import com.skyflow.vault.data.GetResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to retrieve data from the Skyflow vault using a list of Skyflow IDs.
 *
 * 1. Initializes the Skyflow client with a given vault ID.
 * 2. Creates a request to retrieve records based on Skyflow IDs.
 * 3. Specifies that the response should not return tokens.
 * 4. Uses plain text redaction type for the retrieved records.
 * 5. Prints the response to display the retrieved records.
 */
public class GetExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of Skyflow IDs (replace with actual Skyflow IDs)
            ArrayList<String> ids = new ArrayList<>();
            ids.add("a581d205-1969-4350-acbe-a2a13eb871a6"); // Replace with actual Skyflow ID
            ids.add("5ff887c3-b334-4294-9acc-70e78ae5164a"); // Replace with actual Skyflow ID

            // Step 2: Create a GetRequest to retrieve records based on Skyflow IDs
            // The request specifies:
            // - `ids`: The list of Skyflow IDs to retrieve
            // - `table`: The table from which the records will be retrieved
            // - `returnTokens`: Set to false, meaning tokens will not be returned in the response
            // - `redactionType`: Set to PLAIN_TEXT, meaning the retrieved records will have data redacted as plain text
            GetRequest getByIdRequest = GetRequest.builder()
                    .ids(ids)
                    .table("table1") // Replace with the actual table name
                    .returnTokens(false) // Set to false to avoid returning tokens
                    .redactionType(RedactionType.PLAIN_TEXT) // Redact data as plain text
                    .build();

            // Step 3: Send the request to the Skyflow vault and retrieve the records
            GetResponse getByIdResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").get(getByIdRequest); // Replace with actual Vault ID
            System.out.println(getByIdResponse); // Print the response to the console

        } catch (SkyflowException e) {
            // Step 4: Handle any errors that occur during the data retrieval process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
  "data": [
    {
      "card_number": "4555555555555553",
      "email": "john.doe@gmail.com",
      "name": "john doe",
      "skyflowId": "a581d205-1969-4350-acbe-a2a13eb871a6"
    },
    {
      "card_number": "4555555555555559",
      "email": "jane.doe@gmail.com",
      "name": "jane doe",
      "skyflowId": "5ff887c3-b334-4294-9acc-70e78ae5164a"
    }
  ],
  "errors": []
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

### Get tokens

Return tokens for records. Ideal for securely processing sensitive data while maintaining data privacy.

#### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/getExample.java) of get call to retrieve tokens using Skyflow IDs:

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.GetRequest;
import com.skyflow.vault.data.GetResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to retrieve data from the Skyflow vault and return tokens along with the records.
 *
 * 1. Initializes the Skyflow client with a given vault ID.
 * 2. Creates a request to retrieve records based on Skyflow IDs and ensures tokens are returned.
 * 3. Prints the response to display the retrieved records along with the tokens.
 */
public class GetExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of Skyflow IDs (replace with actual Skyflow IDs)
            ArrayList<String> ids = new ArrayList<>();
            ids.add("a581d205-1969-4350-acbe-a2a13eb871a6"); // Replace with actual Skyflow ID
            ids.add("5ff887c3-b334-4294-9acc-70e78ae5164a"); // Replace with actual Skyflow ID

            // Step 2: Create a GetRequest to retrieve records based on Skyflow IDs
            // The request specifies:
            // - `ids`: The list of Skyflow IDs to retrieve
            // - `table`: The table from which the records will be retrieved
            // - `returnTokens`: Set to true, meaning tokens will be included in the response
            GetRequest getTokensRequest = GetRequest.builder()
                    .ids(ids)
                    .table("table1") // Replace with the actual table name
                    .returnTokens(true) // Set to true to include tokens in the response
                    .build();

            // Step 3: Send the request to the Skyflow vault and retrieve the records with tokens
            GetResponse getTokensResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").get(getTokensRequest); // Replace with actual Vault ID
            System.out.println(getTokensResponse); // Print the response to the console

        } catch (SkyflowException e) {
            // Step 4: Handle any errors that occur during the data retrieval process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
  "data": [
    {
      "card_number": "3998-2139-0328-0697",
      "email": "c9a6c9555060@82c092e7.bd52",
      "name": "82c092e7-74c0-4e60-bd52-c9a6c9555060",
      "skyflowId": "a581d205-1969-4350-acbe-a2a13eb871a6"
    },
    {
      "card_number": "3562-0140-8820-7499",
      "email": "6174366e2bc6@59f82e89.93fc",
      "name": "59f82e89-138e-4f9b-93fc-6174366e2bc6",
      "skyflowId": "5ff887c3-b334-4294-9acc-70e78ae5164a"
    }
  ],
  "errors": []
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

### Get By column name and column values

Retrieve records by unique column values. Ideal for querying data without knowing Skyflow IDs, using alternate unique identifiers.

#### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/GetExample.java) of get call to retrieve data using column name and column values:

```java
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.GetRequest;
import com.skyflow.vault.data.GetResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to retrieve data from the Skyflow vault based on column values.
 *
 * 1. Initializes the Skyflow client with a given vault ID.
 * 2. Creates a request to retrieve records based on specific column values (e.g., email addresses).
 * 3. Prints the response to display the retrieved records after redacting sensitive data based on the specified redaction type.
 */
public class GetExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Initialize a list of column values (email addresses in this case)
            ArrayList<String> columnValues = new ArrayList<>();
            columnValues.add("john.doe@gmail.com"); // Example email address
            columnValues.add("jane.doe@gmail.com"); // Example email address

            // Step 2: Create a GetRequest to retrieve records based on column values
            // The request specifies:
            // - `table`: The table from which the records will be retrieved
            // - `columnName`: The column to filter the records by (e.g., "email")
            // - `columnValues`: The list of values to match in the specified column
            // - `redactionType`: Defines how sensitive data should be redacted (set to PLAIN_TEXT here)
            GetRequest getByColumnRequest = GetRequest.builder()
                    .table("table1") // Replace with the actual table name
                    .columnName("email") // The column name to filter by (e.g., "email")
                    .columnValues(columnValues) // The list of column values to match
                    .redactionType(RedactionType.PLAIN_TEXT) // Set the redaction type (e.g., PLAIN_TEXT)
                    .build();

            // Step 3: Send the request to the Skyflow vault and retrieve the records
            GetResponse getByColumnResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").get(getByColumnRequest); // Replace with actual Vault ID
            System.out.println(getByColumnResponse); // Print the response to the console

        } catch (SkyflowException e) {
            // Step 4: Handle any errors that occur during the data retrieval process
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

Sample response:

```json
{
  "data": [
    {
      "card_number": "4555555555555553",
      "email": "john.doe@gmail.com",
      "name": "john doe",
      "skyflowId": "a581d205-1969-4350-acbe-a2a13eb871a6"
    },
    {
      "card_number": "4555555555555559",
      "email": "jane.doe@gmail.com",
      "name": "jane doe",
      "skyflowId": "5ff887c3-b334-4294-9acc-70e78ae5164a"
    }
  ],
  "errors": []
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

### Redaction types

See [`RedactionType`](../docs/api_reference.md#redactiontype) in the API Reference for all available values and their descriptions.

## Update

To update data in your vault, use the `update` method. [`UpdateRequest`](../docs/api_reference.md#updaterequest) accepts the table name, data map, optional tokens, `returnTokens`, and `tokenMode`. Returns an [`UpdateResponse`](../docs/api_reference.md#updateresponse) with the `skyflow_id` and (when `returnTokens=true`) a token per updated column.

### Construct an update request

```java
import com.skyflow.enums.TokenMode;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.UpdateRequest;
import com.skyflow.vault.data.UpdateResponse;

import java.util.HashMap;

/**
 * This example demonstrates how to update records in the Skyflow vault by providing new data and/or tokenized values, along with corresponding UpdateRequest schema.
 *
 */
public class UpdateSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Prepare the data to update in the vault
            // Use a HashMap to store the data that will be updated in the specified table
            HashMap<String, Object> data = new HashMap<>();
            data.put("skyflow_id", "<SKYFLOW_ID>"); // Skyflow ID for identifying the record to update
            data.put("<COLUMN_NAME_1>", "<COLUMN_VALUE_1>"); // Example of a column name and its value to update
            data.put("<COLUMN_NAME_2>", "<COLUMN_VALUE_2>"); // Another example of a column name and its value to update

            // Step 2: Prepare the tokens (if necessary) for certain columns that require tokenization
            // Use a HashMap to specify columns that need tokens in the update request
            HashMap<String, Object> tokens = new HashMap<>();
            tokens.put("<COLUMN_NAME_2>", "<TOKEN_VALUE_2>"); // Example of a column name that should be tokenized

            // Step 3: Create an UpdateRequest to specify the update operation
            // The request includes the table name, token mode, data, tokens, and the returnTokens flag
            UpdateRequest updateRequest = UpdateRequest.builder()
                    .table("<TABLE_NAME>") // Replace with the actual table name to update
                    .tokenMode(TokenMode.ENABLE) // Specifies the tokenization mode (ENABLE means tokenization is applied)
                    .data(data) // The data to update in the record
                    .tokens(tokens) // The tokens associated with specific columns
                    .returnTokens(true) // Specify whether to return tokens in the response
                    .build();

            // Step 4: Send the request to the Skyflow vault and update the record
            UpdateResponse updateResponse = skyflowClient.vault("<VAULT_ID>").update(updateRequest); // Replace with actual Vault ID
            System.out.println(updateResponse); // Print the response to confirm the update result

        } catch (SkyflowException e) {
            // Step 5: Handle any errors that occur during the update operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception for debugging purposes
        }
    }
}
```

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/UpdateExample.java) of update call

```java
import com.skyflow.enums.TokenMode;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.UpdateRequest;
import com.skyflow.vault.data.UpdateResponse;

import java.util.HashMap;

/**
 * This example demonstrates how to update a record in the Skyflow vault with specified data and tokens.
 *
 * 1. Initializes the Skyflow client with a given vault ID.
 * 2. Constructs an update request with data to modify and tokens to include.
 * 3. Sends the request to update the record in the vault.
 * 4. Prints the response to confirm the success or failure of the update operation.
 */
public class UpdateExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Prepare the data to update in the vault
            // A HashMap is used to store the data that will be updated in the specified table
            HashMap<String, Object> data = new HashMap<>();
            data.put("skyflow_id", "5b699e2c-4301-4f9f-bcff-0a8fd3057413"); // Skyflow ID identifies the record to update
            data.put("name", "john doe"); // Updating the "name" column with a new value
            data.put("card_number", "4111111111111115"); // Updating the "card_number" column with a new value

            // Step 2: Prepare the tokens to include in the update request
            // Tokens can be included to update sensitive data with tokenized values
            HashMap<String, Object> tokens = new HashMap<>();
            tokens.put("name", "72b8ffe3-c8d3-4b4f-8052-38b2a7405b5a"); // Tokenized value for the "name" column

            // Step 3: Create an UpdateRequest to define the update operation
            // The request specifies the table name, token mode, data, and tokens for the update
            UpdateRequest updateRequest = UpdateRequest.builder()
                    .table("table1") // Replace with the actual table name to update
                    .tokenMode(TokenMode.ENABLE) // Token mode enabled to allow tokenization of sensitive data
                    .data(data) // The data to update in the record
                    .tokens(tokens) // The tokenized values for sensitive columns
                    .build();

            // Step 4: Send the update request to the Skyflow vault
            UpdateResponse updateResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").update(updateRequest); // Replace with your actual Vault ID
            System.out.println(updateResponse); // Print the response to confirm the update result

        } catch (SkyflowException e) {
            // Step 5: Handle any exceptions that occur during the update operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging purposes
        }
    }
}
```

Sample response:

- When `returnTokens` is set to `true`

```json
{
  "skyflowId": "5b699e2c-4301-4f9f-bcff-0a8fd3057413",
  "name": "72b8ffe3-c8d3-4b4f-8052-38b2a7405b5a",
  "card_number": "4315-7650-1359-9681"
}
```

- When `returnTokens` is set to `false`

```json
{
  "skyflowId": "5b699e2c-4301-4f9f-bcff-0a8fd3057413"
}
```

## Delete

To delete records using Skyflow IDs, use the `delete` method. [`DeleteRequest`](../docs/api_reference.md#deleterequest) accepts a table name and list of Skyflow IDs. Returns a [`DeleteResponse`](../docs/api_reference.md#deleteresponse).

### Construct a delete request

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.DeleteRequest;
import com.skyflow.vault.data.DeleteResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to delete records from a Skyflow vault using specified Skyflow IDs, along with corresponding DeleteRequest schema.
 *
 */
public class DeleteSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Prepare a list of Skyflow IDs for the records to delete
            // The list stores the Skyflow IDs of the records that need to be deleted from the vault
            ArrayList<String> ids = new ArrayList<>();
            ids.add("<SKYFLOW_ID_1>"); // Replace with actual Skyflow ID 1
            ids.add("<SKYFLOW_ID_2>"); // Replace with actual Skyflow ID 2
            ids.add("<SKYFLOW_ID_3>"); // Replace with actual Skyflow ID 3

            // Step 2: Create a DeleteRequest to define the delete operation
            // The request specifies the table from which to delete the records and the IDs of the records to delete
            DeleteRequest deleteRequest = DeleteRequest.builder()
                    .ids(ids) // List of Skyflow IDs to delete
                    .table("<TABLE_NAME>") // Replace with the actual table name from which to delete
                    .build();

            // Step 3: Send the delete request to the Skyflow vault
            DeleteResponse deleteResponse = skyflowClient.vault("<VAULT_ID>").delete(deleteRequest); // Replace with your actual Vault ID
            System.out.println(deleteResponse); // Print the response to confirm the delete result

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the delete operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging purposes
        }
    }
}
```

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/DeleteExample.java) of delete call:

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.DeleteRequest;
import com.skyflow.vault.data.DeleteResponse;

import java.util.ArrayList;

/**
 * This example demonstrates how to delete records from a Skyflow vault using specified Skyflow IDs.
 *
 * 1. Initializes the Skyflow client with a given Vault ID.
 * 2. Constructs a delete request by specifying the IDs of the records to delete.
 * 3. Sends the delete request to the Skyflow vault to delete the specified records.
 * 4. Prints the response to confirm the success or failure of the delete operation.
 */
public class DeleteExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Prepare a list of Skyflow IDs for the records to delete
            // The list stores the Skyflow IDs of the records that need to be deleted from the vault
            ArrayList<String> ids = new ArrayList<>();
            ids.add("9cbf66df-6357-48f3-b77b-0f1acbb69280"); // Replace with actual Skyflow ID 1
            ids.add("ea74bef4-f27e-46fe-b6a0-a28e91b4477b"); // Replace with actual Skyflow ID 2
            ids.add("47700796-6d3b-4b54-9153-3973e281cafb"); // Replace with actual Skyflow ID 3

            // Step 2: Create a DeleteRequest to define the delete operation
            // The request specifies the table from which to delete the records and the IDs of the records to delete
            DeleteRequest deleteRequest = DeleteRequest.builder()
                    .ids(ids) // List of Skyflow IDs to delete
                    .table("table1") // Replace with the actual table name from which to delete
                    .build();

            // Step 3: Send the delete request to the Skyflow vault
            DeleteResponse deleteResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").delete(deleteRequest); // Replace with your actual Vault ID
            System.out.println(deleteResponse); // Print the response to confirm the delete result

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the delete operation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging purposes
        }
    }
}
```

Sample response:

```json
{
  "deletedIds": [
    "9cbf66df-6357-48f3-b77b-0f1acbb69280",
    "ea74bef4-f27e-46fe-b6a0-a28e91b4477b",
    "47700796-6d3b-4b54-9153-3973e281cafb"
  ]
}
```

## Query

To retrieve data with SQL queries, use the `query` method. [`QueryRequest`](../docs/api_reference.md#queryrequest) accepts a `query` string. Returns a [`QueryResponse`](../docs/api_reference.md#queryresponse).

### Construct a query request

Refer to [Query your data](https://docs.skyflow.com/query-data/) and [Execute Query](https://docs.skyflow.com/record/#QueryService_ExecuteQuery) for guidelines and restrictions on supported SQL statements, operators, and keywords.

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.QueryRequest;
import com.skyflow.vault.data.QueryResponse;

/**
 * This example demonstrates how to execute a custom SQL query on a Skyflow vault, along with QueryRequest schema.
 *
 */
public class QuerySchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Define the SQL query to execute on the Skyflow vault
            // Replace "<YOUR_SQL_QUERY>" with the actual SQL query you want to run
            String query = "<YOUR_SQL_QUERY>"; // Example: "SELECT * FROM table1 WHERE column1 = 'value'"

            // Step 2: Create a QueryRequest with the specified SQL query
            QueryRequest queryRequest = QueryRequest.builder()
                    .query(query) // SQL query to execute
                    .build();

            // Step 3: Execute the query request on the specified Skyflow vault
            QueryResponse queryResponse = skyflowClient.vault("<VAULT_ID>").query(queryRequest); // Replace <VAULT_ID> with your actual Vault ID
            System.out.println(queryResponse); // Print the response containing the query results

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the query execution
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging
        }
    }
}
```

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/QueryExample.java) of query call

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.QueryRequest;
import com.skyflow.vault.data.QueryResponse;

/**
 * This example demonstrates how to execute a SQL query on a Skyflow vault to retrieve data.
 *
 * 1. Initializes the Skyflow client with the Vault ID.
 * 2. Constructs a query request with a specified SQL query.
 * 3. Executes the query against the Skyflow vault.
 * 4. Prints the response from the query execution.
 */
public class QueryExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Define the SQL query
            // Example query: Retrieve all records from the "cards" table with a specific skyflow_id
            String query = "SELECT * FROM cards WHERE skyflow_id='3ea3861-x107-40w8-la98-106sp08ea83f'";

            // Step 2: Create a QueryRequest with the SQL query
            QueryRequest queryRequest = QueryRequest.builder()
                    .query(query) // SQL query to execute
                    .build();

            // Step 3: Execute the query request on the specified Skyflow vault
            QueryResponse queryResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").query(queryRequest); // Vault ID: 9f27764a10f7946fe56b3258e117
            System.out.println(queryResponse); // Print the query response (contains query results)

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the query execution
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging
        }
    }
}
```

Sample response:

```json
{
  "fields": [
    {
      "card_number": "XXXXXXXXXXXX1112",
      "name": "S***ar",
      "skyflowId": "3ea3861-x107-40w8-la98-106sp08ea83f",
      "tokenizedData": null
    }
  ]
}
```

> **Note:** The response key is `skyflowId`. The legacy `skyflow_id` key is deprecated and will be removed in an upcoming release.

## Upload File

To upload files to a Skyflow vault, use the `uploadFile` method. [`FileUploadRequest`](../docs/api_reference.md#fileuploadrequest) accepts the table name, column name, optional skyflow ID, and a file source (`fileObject`, `filePath`, or `base64`). Returns a [`FileUploadResponse`](../docs/api_reference.md#fileuploadresponse).

### Construct a file upload request

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.FileUploadRequest;
import com.skyflow.vault.data.FileUploadResponse;

/**
 * This example demonstrates how to upload a file to a Skyflow vault, along with the UploadFileRequest schema.
 *
 */
public class UploadFileSchema {
    public static void main(String[] args) {
        try {
            // Initialize Skyflow client
            // Step 1: Specify file Object
            File file = new File("<FILE_PATH>");

            // Step 2: Create an UploadFileRequest with the file details
            FileUploadRequest uploadFileRequest = FileUploadRequest.builder()
                    .fileObject(file)            // File object
                    .table("<SENSITIVE_TABLE_NAME>") // Vault table to upload into
                    .columnName("<COLUMN_NAME>")     // Column to assign to the uploaded file
                    .skyflowId("<SKYFLOW_ID>")       // Skyflow id of the record
                    .build();

            // Step 3: Execute the file upload request on the specified Skyflow vault
            FileUploadResponse fileUploadResponse = skyflowClient.vault().uploadFile(uploadFileRequest);
            System.out.println("File Upload Response: " + fileUploadResponse);

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions that occur during the upload
            System.out.println("Error occurred during file upload:");
            e.printStackTrace(); // Print the exception stack trace for debugging
        }
    }
}

```

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/vault/FileUploadExample.java) of file upload call
```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.data.FileUploadRequest;
import com.skyflow.vault.data.FileUploadResponse;

/**
 * This example demonstrates how to upload a file to a Skyflow vault.
 *
 * 1. Initializes the Skyflow client with the Vault ID.
 * 2. Constructs a file upload request with the file path, table name, and file name.
 * 3. Executes the upload request against the Skyflow vault.
 * 4. Prints the response from the upload.
 */
public class UploadFileExample {
    public static void main(String[] args) {
        try {
            // Initialize Skyflow client
            // Step 1: Specify file Object
            File file = new File("test/sample.txt");

            // Step 2: Create an UploadFileRequest with the file details
            FileUploadRequest uploadFileRequest = FileUploadRequest.builder()
                    .fileObject(file) // File object
                    .table("cards") // Vault table to upload into
                    .columnName("file") // Column to assign to the uploaded file
                    .skyflowId("c9312531-2087-439a-bd26-74c41f24db83")  // Skyflow id of the record
                    .build();

            // Step 3: Execute the file upload request
            FileUploadResponse uploadResponse = skyflowClient.vault("9f27764a10f7946fe56b3258e117").uploadFile(uploadFileRequest);
            System.out.println("File Upload Response: " + fileUploadResponse);

        } catch (SkyflowException e) {
            // Step 4: Handle any exceptions during the upload
            System.out.println("Error occurred during file upload:");
            e.printStackTrace(); // Print exception details for debugging
        }
    }
}

```

Sample response:

```json
{
  "skyflowId": "c9312531-2087-439a-bd26-74c41f24db83",
  "errors": null
}
```

# Detect

Skyflow Detect finds and de-identifies sensitive data in strings and files (documents, spreadsheets, images and audio), re-identifies vault tokens on demand, and screens text against guardrails for toxicity and denied topics. The skyvault SDK exposes it through `DetectController`, returned by `skyflowClient.detect()` and `skyflowClient.detect(vaultId)`. Every request is scoped to that vault, and the controller honours the same credentials, timeouts and retries as `vault()`.

These methods replace `deidentifyText`, `reidentifyText`, `deidentifyFile` (old shape) and `getDetectRun`; see [Migrate to the new Detect methods](../docs/migrate_detect.md) if you call those.

Detect configurations are created in [Skyflow Studio](https://docs.skyflow.com) or through the Detect configurations management API. The SDK does not create, update or delete them.

| Method | Request | Response | Description |
|--------|---------|----------|-------------|
| `deidentifyString(DeidentifyStringRequest)` | `com.skyflow.detect.DeidentifyStringRequest` | `com.skyflow.detect.DeidentifyStringResponse` | Detect and replace sensitive data in a string |
| `deidentifyFile(DeidentifyFileRequest)` | `com.skyflow.detect.DeidentifyFileRequest` | `com.skyflow.detect.DeidentifyFileResponse` | Submit a file for de-identification, optionally polling the run to completion |
| `reidentifyString(ReidentifyStringRequest)` | `com.skyflow.detect.ReidentifyStringRequest` | `com.skyflow.detect.ReidentifyStringResponse` | Replace tokens in a string with their original or redacted values |
| `reidentifyFile(ReidentifyFileRequest)` | `com.skyflow.detect.ReidentifyFileRequest` | `com.skyflow.detect.ReidentifyFileResponse` | Replace tokens in a file with their original or redacted values |
| `getRun(GetRunRequest)` | `com.skyflow.detect.GetRunRequest` | `com.skyflow.detect.GetRunResponse` | Retrieve the status and outputs of a Detect file run |
| `checkGuardrails(CheckGuardrailsRequest)` | `com.skyflow.detect.CheckGuardrailsRequest` | `com.skyflow.detect.CheckGuardrailsResponse` | Screen text for toxicity and denied topics |

## Before you start
- **Role.** The service account needs the Detect Invoker, Detect Manager or Vault Owner role on the vault. Detect Invoker can de-identify data and write vault tokens into the vault; Detect Manager adds the ability to create, update and delete Detect configurations. Re-identifying values stored as `VAULT_TOKEN` is governed like detokenization: the caller also needs a policy that grants the Detokenization action on the destination table and columns, unless it is a Vault Owner. Detect Invoker or Detect Manager alone is not enough.
- **Configuration.** `configurationId` is the id of a Detect configuration created through the management API; the SDK does not create, update or delete them. The alternative is an inline `DetectConfiguration` passed as `configuration` (see [Detect configuration](#detect-configuration)). Both are optional: with neither set the SDK sends only the vault id and the run uses the vault's default Detect settings. Sending both is rejected by the API with HTTP 400.
- **Destination for vault tokens.** An entity de-identified with `VAULT_TOKEN` stores its value in the `table.column` named by `destination`. That table and column must already exist in the vault; Detect writes into them but does not create them.
- **Where the values come from.**
  - `<CONFIGURATION_ID>`: open the configuration in Studio under your vault's Detect settings and copy its id, or take the `id` returned when you create one through the management API.
  - `<TABLE>.<COLUMN>`: a table and column of the vault schema (Studio: vault > **Schema**) with tokenization enabled; `VAULT_TOKEN` values are stored there and re-identified from there.
  - `RedactionType`: `PLAIN_TEXT`, `MASKED` or `REDACTED`, the same values `get` and `detokenize` use.
  - If you do not have a vault yet, start at [Try Skyflow](https://skyflow.com/try-skyflow); the [Skyflow docs](https://docs.skyflow.com) cover Studio, schemas and tokenization.
- **API reference.** Every Detect request, response and configuration class is listed in the [API reference](../docs/api_reference.md#detect-api). Errors are listed under [Detect errors](#detect-errors).

## Deidentify string

`DeidentifyStringRequest` takes the text plus, optionally, `configurationId` (a stored Detect configuration) or `configuration` (an inline `DetectConfiguration`). Both are sent exactly as supplied. With neither set the SDK sends only the vault id and the server applies the vault's defaults; sending both is rejected by the API (see [Before you start](#before-you-start)). The SDK fills the vault id into the configuration from the controller.

```java
import com.skyflow.detect.*;

// Stored configuration
DeidentifyStringResponse response = skyflowClient.detect().deidentifyString(
        DeidentifyStringRequest.builder()
                .text("My name is John Doe, and my email is johndoe@acme.com.")
                .configurationId("<CONFIGURATION_ID>")
                .build());

System.out.println(response.getProcessedText());
// My name is [NAME_1], and my email is [EMAIL_ADDRESS_1].

// Inline configuration
DetectConfiguration configuration = DetectConfiguration.builder()
        .detect(Detect.builder()
                .entities(Arrays.asList(
                        Entity.builder()
                                .entityType(EntityType.NAME)
                                .deidentificationType(DeidentificationType.VAULT_TOKEN)
                                .destination("<TABLE>.<COLUMN>")      // skyvault: table.column that stores the value
                                .build(),
                        Entity.builder()
                                .entityType(EntityType.ALL)
                                .deidentificationType(DeidentificationType.ENTITY_UNIQUE_COUNTER)
                                .build()))
                .skip(Collections.singletonList("Skyflow"))
                .returnEntities(ReturnEntitiesType.EXCLUDE_SENSITIVE_DATA)
                .build())
        .build();

response = skyflowClient.detect().deidentifyString(
        DeidentifyStringRequest.builder()
                .text("My name is John Doe, and my email is johndoe@acme.com.")
                .configuration(configuration)
                .build());

for (DetectedEntity entity : response.getEntities()) {
    System.out.println(entity.getEntityType() + " " + entity.getToken()
            + " [" + entity.getLocation().getStartIndex() + "," + entity.getLocation().getEndIndex() + "]");
}
System.out.println(response.getMetrics().getWordCount());
```

`DeidentifyStringResponse` carries `getProcessedText()`, `getEntities()` (a `List<DetectedEntity>` with token, entity type, location and confidence scores; never `null`) and `getMetrics()`. As JSON, the inline-configuration response above looks like this (`value` is empty unless `returnEntities` is `ALL`):

```json
{
  "processedText": "My name is [NAME_1], and my email is [EMAIL_ADDRESS_1].",
  "entities": [
    {
      "token": "NAME_1",
      "value": "",
      "location": { "startIndex": 11, "endIndex": 19, "startIndexProcessed": 11, "endIndexProcessed": 19 },
      "entityType": "NAME",
      "entityScores": { "NAME": 0.9152 }
    },
    {
      "token": "EMAIL_ADDRESS_1",
      "value": "",
      "location": { "startIndex": 37, "endIndex": 53, "startIndexProcessed": 37, "endIndexProcessed": 54 },
      "entityType": "EMAIL_ADDRESS",
      "entityScores": { "EMAIL_ADDRESS": 0.8955 }
    }
  ],
  "metrics": { "size": 0.05, "wordCount": 10, "characterCount": 54, "slides": null, "pages": null, "duration": null }
}
```

With `VAULT_TOKEN` the token carries the vault token of the stored value instead of a counter, for example `[NAME_daa78453-9ca9-4ba5-a3ef-91934c11196c]`; only those tokens can be re-identified later.

## Detect configuration

`DetectConfiguration` is the inline form of a stored configuration and accepts the same options. `detect` applies to string and file inputs; `fileMapping` and `media` apply to file inputs only.

| Class | Builder methods | Notes |
|-------|-----------------|-------|
| `Detect` | `entities`, `objectEntities`, `restrict`, `skip`, `customTypes`, `returnEntities` | `restrict` and `skip` are regexes that are always, respectively never, treated as sensitive. `returnEntities` is `EXCLUDE_SENSITIVE_DATA` (server default), `ALL` or `NONE`. |
| `Entity` | `entityType`, `deidentificationType`, `destination`, `transformation`, `includePrefix`, `prefixOverride` | `entityType` defaults to `ALL`. `deidentificationType` is `ENTITY_UNIQUE_COUNTER` (server default), `ENTITY_ONLY`, `MASK` or `VAULT_TOKEN`. `destination`, `includePrefix` and `prefixOverride` apply only with `VAULT_TOKEN`: `includePrefix` is `YES` (server default), `NO` (raw token, cannot be re-identified) or `INCLUDE_PREFIX_UNSPECIFIED` (field omitted); `prefixOverride` replaces the entity-type prefix in the token and is not valid with `includePrefix` `NO`. |
| `Transformation` / `ShiftDates` | `shiftDates(ShiftDates)`; `minDays`, `maxDays` | Shifts detected dates by a random number of days within the range. |
| `CustomType` | `label`, `match`, `deidentificationType`, `destination`, `includePrefix`, `prefixOverride` | A regex-defined entity type. `label` is reported as the entity type of its matches and is the default token prefix. The remaining fields work as on `Entity`; `destination` is required with `VAULT_TOKEN`. |
| `ObjectEntity` | `entityType`, `deidentificationType` | Visual objects in images: `FACE`, `LICENSE_PLATE`, `LOGO`, `SIGNATURE` or `ALL`, handled with `REDACT` or `UNREDACT`. File inputs only. |
| `FileMapping` | `source`, `destination`, `outputFileNameSuffix`, `entitiesDestination`, `objectEntitiesDestination` | Where the processed file and the entity files are written. File inputs only. |
| `Media` | `audio(Audio)`, `document(Document)`, `image(Image)` | Media-type options. File inputs only. |
| `Audio` / `Bleep` | `outputProcessedAudio`, `outputTranscription`, `bleep`; `startPadding`, `stopPadding`, `frequency`, `gain` | `outputTranscription` is `NONE`, `TRANSCRIPTION`, `MEDICAL_TRANSCRIPTION`, `DIARIZED_TRANSCRIPTION` or `MEDICAL_DIARIZED_TRANSCRIPTION`. `outputProcessedAudio` (server default `true`) and a transcription cannot be requested together: set `outputProcessedAudio(false)` when you ask for a transcription, or the API rejects the request. `Bleep` is the tone laid over detected speech; paddings are in seconds, frequency in Hz. |
| `Document` / `Pdf` | `pdf(Pdf)`; `processingMode`, `density`, `maxResolution` | `processingMode` is `NONE`, `OCR` or `TEXT_LAYER`. `density` is the rendering DPI. |
| `Image` | `outputProcessedImage`, `outputOcrText`, `maskingMethod` | `maskingMethod` is `NONE`, `BLUR` or `BLACKBOX`. |

```java
DetectConfiguration configuration = DetectConfiguration.builder()
        .detect(Detect.builder()
                .entities(Arrays.asList(
                        Entity.builder()
                                .entityType(EntityType.DOB)
                                .deidentificationType(DeidentificationType.ENTITY_UNIQUE_COUNTER)
                                .transformation(Transformation.builder()
                                        .shiftDates(ShiftDates.builder().minDays(10).maxDays(30).build())
                                        .build())
                                .build(),
                        Entity.builder().entityType(EntityType.ALL).build()))
                .objectEntities(Collections.singletonList(
                        ObjectEntity.builder()
                                .entityType(ObjectEntityType.FACE)
                                .deidentificationType(ObjectDeidentificationType.REDACT)
                                .build()))
                .customTypes(Collections.singletonList(
                        CustomType.builder()
                                .label("EMPLOYEE_ID")
                                .match(Collections.singletonList("EMP-[0-9]{6}"))
                                .build()))
                .restrict(Collections.singletonList("[0-9]{3}-[0-9]{2}-[0-9]{4}"))
                .build())
        .media(Media.builder()
                .image(Image.builder().maskingMethod(MaskingMethod.BLUR).outputOcrText(true).build())
                .document(Document.builder()
                        .pdf(Pdf.builder().processingMode(PdfProcessingMode.OCR).build())
                        .build())
                .audio(Audio.builder()
                        .outputProcessedAudio(false)          // required when asking for a transcription
                        .outputTranscription(OutputTranscriptionType.TRANSCRIPTION)
                        .bleep(Bleep.builder().startPadding(0.5f).stopPadding(0.5f).build())
                        .build())
                .build())
        .build();
```

## Deidentify file

File de-identification is asynchronous on the API: the submit call returns a run id and the result is retrieved from the run. `deidentifyFile` exposes both modes.

> [!WARNING]
> **`deidentifyFile` does not wait for the result unless you set `pollOptions`.** Without it the call returns only the run id: `getStatus()` is `null`, `getOutput()` is empty and nothing is written to disk. Code that reads the outputs straight after the call compiles and runs, and the missing files only show up downstream. Set `pollOptions` to block until the run completes, or keep the run id and call [`getRun`](#get-run). If you are migrating from `deidentifyText`-era code that always waited, see [Migrate to the new Detect methods](../docs/migrate_detect.md#step-4-deidentifyfile-new-request-and-response).

- **Submit only** (default): one call, returns `getRunId()`. `getStatus()` is `null` and nothing is written to disk. Retrieve the result later with [`getRun`](#get-run).
- **Submit and poll**: set `pollOptions`. The SDK polls the run with exponential backoff (1, 2, 4, 8, 16, then 32 seconds between lookups) until it is `SUCCESS`, `FAILED` or `UNKNOWN`, or until `waitTime` (default 60 s, max 300) or `maxAttempts` (default 23, max 23) is used up. If the budget runs out the response carries the run id with `IN_PROGRESS` or `QUEUED` so you can resume with `getRun`.

The file is supplied in exactly one of three ways: `filePath(String)`, `file(File)`, or `value` plus a `DeidentifySourceType` `dataSource` (`BASE64`, the `SKYFLOW_ID` of a file record in the vault, or `PRESIGNED_URL`). `file` and `filePath` read a local file when the request is sent, send it as `BASE64` and infer `dataFormat` from its extension. Passing more than one of `filePath`, `file` and `value`, or none of them, is rejected before any network call. `configurationId` and `configuration` follow the same rules as for strings: both optional, sent as supplied, vault defaults when neither is set, and both together rejected by the API (see [Before you start](#before-you-start)).

`dataFormat` accepts every `DeidentifyFileDataFormat`: `BMP`, `CSV`, `DCM`, `DOC`, `DOCX`, `GIF`, `JPEG`, `JPG`, `JSON`, `JSONL`, `MP3`, `PDF`, `PNG`, `PPT`, `PPTX`, `TIF`, `TIFF`, `TXT`, `WAV`, `XLS`, `XLSX`, `XML` and `ZIP`. The `VAULT_TOKEN` de-identification type is supported only for `TXT`, `CSV`, `JSON`, `JSONL`, `XML`, `DOCX`, `XLSX` and `PPTX`.

`outputDirectory` is meaningful only when polling. Setting it without `pollOptions` fails client-side validation with a `SkyflowException` before any request is sent.

```java
// Submit only
DeidentifyFileResponse submitted = skyflowClient.detect().deidentifyFile(
        DeidentifyFileRequest.builder()
                .filePath("/data/intake/patient-notes.pdf")   // BASE64 + pdf inferred
                .configurationId("<CONFIGURATION_ID>")
                .build());
String runId = submitted.getRunId();

// Submit and poll
DeidentifyFileResponse response = skyflowClient.detect().deidentifyFile(
        DeidentifyFileRequest.builder()
                .filePath("/data/intake/patient-notes.pdf")
                .configurationId("<CONFIGURATION_ID>")
                .pollOptions(PollOptions.builder().waitTime(120).build())
                .outputDirectory("/data/processed")           // optional
                .build());

switch (response.getStatus()) {
    case SUCCESS:
        // For file-based requests the outputs are already on disk:
        //   /data/processed/processed-patient-notes.pdf    the redacted file
        //   /data/processed/processed-entities-patient-notes.json   the detected entities
        // response.getOutput() and getMetrics() carry the same data.
        break;
    case FAILED:
        System.err.println(response.getMessage());
        break;
    default:            // IN_PROGRESS or QUEUED: budget ran out, resume with getRun(runId)
        break;
}
```

Outputs are written only when polling reached `SUCCESS`, the request was built from a local file, and the run delivered them as base64. A request built from a `SKYFLOW_ID` or `PRESIGNED_URL` value has no local name to derive from, and presigned-URL outputs are not fetched, so in those cases read `getOutput()` and write the files yourself. Files are named `processed-<input name>.<extension>`, with the entities output as `processed-entities-<input name>.json` (and `processed-object-entities-<input name>.json` for PDFs, Office documents and images, which can carry visual objects; a plain-text file yields the first two only); `outputDirectory` is created if missing and defaults to the working directory. Every file is written directly inside that directory: an existing symbolic link at an output name is never followed, and a name that would resolve outside the directory fails with a `SkyflowException` instead of being written. Polling blocks the calling thread.

As JSON, a submit-only response is just the run id, and a polled run that succeeded looks like this:

```json
{ "runId": "0927a82c-7dd6-437a-ba5e-1eeb00f9f45c", "status": null, "outputType": null, "output": [], "metrics": null, "message": null }
```

```json
{
  "runId": "0927a82c-7dd6-437a-ba5e-1eeb00f9f45c",
  "status": "SUCCESS",
  "outputType": "BASE64",
  "output": [
    { "processedFile": "<base64>", "processedFileType": "REDACTED_FILE", "processedFileExtension": "PDF" },
    { "processedFile": "<base64>", "processedFileType": "ENTITIES", "processedFileExtension": "JSON" },
    { "processedFile": "<base64>", "processedFileType": "OBJECT_ENTITIES", "processedFileExtension": "JSON" }
  ],
  "metrics": { "size": 48.21, "wordCount": null, "characterCount": null, "slides": null, "pages": 2, "duration": null },
  "message": ""
}
```

### Polling from a worker thread

With `pollOptions` set, `deidentifyFile` polls on the thread that called it: each lookup is a synchronous `getRun` followed by a sleep, until the run is terminal or the budget runs out. No other thread, lock or connection is held while it waits, so other SDK calls are unaffected, but the calling thread is. If that thread is your main thread, a request thread or an event loop, run the call elsewhere.

**Run the blocking call on a thread you own.** Simplest when you process a few files at a time. The SDK still enforces the budget and writes outputs to disk; your thread is parked for the whole poll. [DeidentifyFileAsyncSample.java](samples/src/main/java/com/example/detect/DeidentifyFileAsyncSample.java) runs several files this way on a bounded pool.

```java
ExecutorService pool = Executors.newFixedThreadPool(4);   // or Executors.newVirtualThreadPerTaskExecutor() on JDK 21+

pool.execute(() -> {
    try {
        DeidentifyFileResponse response = skyflowClient.detect().deidentifyFile(
                DeidentifyFileRequest.builder()
                        .filePath("/data/intake/patient-notes.pdf")
                        .configurationId("<CONFIGURATION_ID>")
                        .pollOptions(PollOptions.builder().waitTime(120).build())
                        .outputDirectory("/data/processed")
                        .build());
        handle(response);                      // SUCCESS, FAILED, UNKNOWN, or IN_PROGRESS/QUEUED if the budget ran out
    } catch (SkyflowException e) {
        handleError(e);                        // catch inside the task; an uncaught exception only ends this thread
    }
});
```

Use `pool.submit(...)` instead of `execute` if you want a `Future` to cancel with: interrupting the thread wakes the sleep and the SDK returns the last run it saw. Bound the pool, since every in-flight run parks one thread.

**Submit only, then poll `getRun` on a scheduler.** Best for services and anything concurrent. No thread is held between lookups, so one scheduler thread serves any number of runs. You control the backoff and budget, and you write the outputs yourself since the SDK only writes them when it polls.

```java
ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

String runId = skyflowClient.detect().deidentifyFile(
        DeidentifyFileRequest.builder()
                .filePath("/data/intake/patient-notes.pdf")
                .configurationId("<CONFIGURATION_ID>")
                .build())                      // no pollOptions: returns the run id immediately
        .getRunId();

scheduler.schedule(new Runnable() {
    long delaySeconds = 1;

    @Override
    public void run() {
        try {
            GetRunResponse run = skyflowClient.detect().getRun(GetRunRequest.builder().runId(runId).build());
            switch (run.getStatus()) {
                case SUCCESS: case FAILED: case UNKNOWN:
                    handle(run);
                    return;
                default:                       // QUEUED, IN_PROGRESS
                    scheduler.schedule(this, delaySeconds, TimeUnit.SECONDS);
                    delaySeconds = Math.min(delaySeconds * 2, 32);
            }
        } catch (SkyflowException e) {
            handleError(e);
        }
    }
}, 0, TimeUnit.SECONDS);
```

Either way the main thread only pays for the submit round trip. Avoid `new Thread(...)` per file or `CompletableFuture.runAsync` on the common pool for anything that runs at scale: the first has no bound on threads, and the second blocks a shared pool sized for CPU work.

## Reidentify string

Re-identification looks tokens up in the vault, so it applies to values that were de-identified with `VAULT_TOKEN`. Placeholders produced by `ENTITY_UNIQUE_COUNTER`, `ENTITY_ONLY` or `MASK` are not stored anywhere and cannot be re-identified.

`ReidentifyStringRequest` takes the tokenized text and an optional list of `RedactionLevel` rules. For skyvault vaults each rule names an `entityName` and the `redactionType` to apply to it: `PLAIN_TEXT` reveals the original value, `MASKED` masks it, `REDACTED` keeps the token. `RedactionType.DEFAULT` belongs to `get` and `detokenize`; the Detect API does not accept it in a `RedactionLevel`. Without rules every token is replaced by its original value.

The text to re-identify is the `processedText` of a de-identification that used `VAULT_TOKEN`. A vault token carries the token of the value stored in the `table.column` destination, for example `[NAME_daa78453-9ca9-4ba5-a3ef-91934c11196c]`, not the `[NAME_1]` counter placeholder, so the round trip is:

```java
// 1. De-identify with VAULT_TOKEN: the value is stored in <TABLE>.<COLUMN> and replaced by its vault token.
DeidentifyStringResponse deidentified = skyflowClient.detect().deidentifyString(
        DeidentifyStringRequest.builder()
                .text("My name is John Doe and my email is johndoe@acme.com.")
                .configuration(DetectConfiguration.builder()
                        .detect(Detect.builder()
                                .entities(Arrays.asList(
                                        Entity.builder()
                                                .entityType(EntityType.NAME)
                                                .deidentificationType(DeidentificationType.VAULT_TOKEN)
                                                .destination("<TABLE>.<COLUMN>")
                                                .build(),
                                        Entity.builder()
                                                .entityType(EntityType.EMAIL_ADDRESS)
                                                .deidentificationType(DeidentificationType.VAULT_TOKEN)
                                                .destination("<TABLE>.<COLUMN>")
                                                .build()))
                                .build())
                        .build())
                .build());
String tokenized = deidentified.getProcessedText();
// My name is [NAME_daa78453-9ca9-4ba5-a3ef-91934c11196c] and my email is [EMAIL_ADDRESS_3f0c…].

// 2. Re-identify: every vault token is replaced by its original value.
ReidentifyStringResponse original = skyflowClient.detect().reidentifyString(
        ReidentifyStringRequest.builder().text(tokenized).build());
System.out.println(original.getProcessedText());
// My name is John Doe and my email is johndoe@acme.com.

// 3. Or choose how each entity type is rendered.
ReidentifyStringResponse rendered = skyflowClient.detect().reidentifyString(
        ReidentifyStringRequest.builder()
                .text(tokenized)
                .redactionLevel(Arrays.asList(
                        RedactionLevel.builder()
                                .entityName(EntityType.NAME)
                                .redactionType(RedactionType.PLAIN_TEXT)
                                .build(),
                        RedactionLevel.builder()
                                .entityName(EntityType.EMAIL_ADDRESS)
                                .redactionType(RedactionType.MASKED)
                                .build()))
                .build());
System.out.println(rendered.getProcessedText());
// My name is John Doe and my email is j*******@acme.com.
```

As JSON, the plain re-identification response is:

```json
{ "processedText": "My name is John Doe and my email is johndoe@acme.com.", "metrics": { "size": 0.05, "wordCount": 10, "characterCount": 54, "slides": null, "pages": null, "duration": null } }
```

A `RedactionLevel` names one source and one replacement. On skyvault vaults the source is an `entityName` and the replacement a `redactionType`, the same `com.skyflow.enums.RedactionType` that `get` and `detokenize` use. The skyvault SDK's `RedactionLevel` has only these two fields; the flowvault SDK's has `tokenGroupName` and `redactionPattern` instead. Both are optional on the API and are sent as given.

## Reidentify file

`reidentifyFile` is synchronous: the re-identified file comes back in the response, not through a run id. `ReidentifyFileRequest` takes a `dataSource` (`ReidentifySourceType.BASE64` or `PRESIGNED_URL`; re-identification does not accept a skyflow id as the source), the matching `value`, an optional `dataFormat` (a `ReidentifyFileDataFormat`) and the same optional `RedactionLevel` rules as `reidentifyString`. `dataFormat` is limited to the formats that support `VAULT_TOKEN`: `TXT`, `CSV`, `JSON`, `JSONL`, `XML`, `DOCX`, `XLSX` and `PPTX`.

```java
byte[] content = Files.readAllBytes(Paths.get("tokenized.txt"));

ReidentifyFileResponse response = skyflowClient.detect().reidentifyFile(
        ReidentifyFileRequest.builder()
                .dataSource(ReidentifySourceType.BASE64)
                .value(Base64.getEncoder().encodeToString(content))
                .dataFormat(ReidentifyFileDataFormat.TXT)
                .redactionLevel(Collections.singletonList(
                        RedactionLevel.builder()
                                .entityName(EntityType.NAME)
                                .redactionType(RedactionType.PLAIN_TEXT)
                                .build()))
                .build());

if (response.getStatus() == DetectRunStatus.SUCCESS) {
    for (ReidentifyFileOutput output : response.getOutput()) {
        if (response.getOutputType() == ReidentifySourceType.BASE64) {
            byte[] processed = Base64.getDecoder().decode(output.getProcessedFile());
            Files.write(Paths.get("reidentified-tokenized." + output.getProcessedFileExtension().name().toLowerCase()), processed);
        } else {
            // PRESIGNED_URL: download it yourself, and do not log it; anyone holding the URL can fetch the file.
            System.out.println(output.getProcessedFileType() + " is available at a presigned URL");
        }
    }
}
```

`ReidentifyFileResponse` carries `getStatus()`, `getOutputType()`, `getOutput()` (never `null`) and `getMetrics()`. As JSON:

```json
{
  "status": "SUCCESS",
  "outputType": "BASE64",
  "output": [ { "processedFile": "<base64>", "processedFileType": "REIDENTIFIED_FILE", "processedFileExtension": "TXT" } ],
  "metrics": { "size": 0.31, "wordCount": 52, "characterCount": 318, "slides": null, "pages": null, "duration": null }
}
```

## Get run

File de-identification is asynchronous: the submit call returns a run id, and `getRun` retrieves the run's status and, once it has succeeded, its outputs. `GetRunResponse.getOutput()` is empty and `getOutputType()` and `getMetrics()` are `null` until the run completes.

```java
GetRunResponse run = skyflowClient.detect().getRun(
        GetRunRequest.builder().runId("<RUN_ID>").build());

switch (run.getStatus()) {
    case SUCCESS:
        for (FileOutput output : run.getOutput()) {
            // output.getProcessedFileType() is REDACTED_FILE, ENTITIES or OBJECT_ENTITIES;
            // output.getProcessedFileExtension() is a DeidentifyFileDataFormat such as PDF or JSON.
            if (run.getOutputType() == DeidentifySourceType.BASE64) {
                byte[] processed = Base64.getDecoder().decode(output.getProcessedFile());
                Files.write(Paths.get("processed-" + output.getProcessedFileType() + "." + output.getProcessedFileExtension().name().toLowerCase()), processed);
            } else {
                // PRESIGNED_URL: download it yourself; the SDK never fetches or logs presigned URLs.
            }
        }
        break;
    case FAILED:
        System.err.println(run.getMessage());
        break;
    default:            // QUEUED, IN_PROGRESS, UNKNOWN
        // poll again later
}
```

`GetRunResponse` has the same JSON shape as a polled `DeidentifyFileResponse` (see [Deidentify file](#deidentify-file)), with `runId` echoed from the request.

## Check guardrails

`checkGuardrails` screens text for toxicity and for a list of denied topics, which makes it a natural pre-LLM check. `checkToxicity` and `denyTopics` are optional: the SDK sends each one only when you set it and does not fill in a default. The server evaluates toxicity only when `checkToxicity(true)` is sent; with `denyTopics` alone, `getToxic()` is `false` even for toxic text, so set `checkToxicity(true)` explicitly whenever you want that check. A request with neither field is rejected with HTTP 400. The response is passed through as returned, so `getToxic()`, `getDeniedTopic()` and `getValidation()` carry exactly what the API sent back.

```java
CheckGuardrailsResponse response = skyflowClient.detect().checkGuardrails(
        CheckGuardrailsRequest.builder()
                .text(userPrompt)
                .checkToxicity(true)
                .denyTopics(Arrays.asList("politics", "medical advice"))
                .build());

if (response.getValidation() == GuardrailsValidation.FAILED) {
    throw new IllegalArgumentException("blocked: toxic=" + response.getToxic() + " deniedTopic=" + response.getDeniedTopic());
}
```

As JSON, a response that failed both checks is:

```json
{ "text": "<the input text>", "validation": "FAILED", "toxic": true, "deniedTopic": true }
```

A check you did not request comes back as `null`. Sending neither `checkToxicity` nor `denyTopics` is rejected by the API.

## Detect errors

All Detect methods throw `SkyflowException` as described in [Error Handling](#error-handling); `getHttpCode()`, `getMessage()` and `getRequestId()` identify the failure, and the request id is what Skyflow support asks for. Client-side validation fails before any network call with HTTP code 400 and no request id. Server-side failures carry the API's message, for example a `RedactionLevel` that uses `RedactionType.DEFAULT`:

```java
try {
    skyflowClient.detect().reidentifyString(
            ReidentifyStringRequest.builder()
                    .text(tokenized)
                    .redactionLevel(Collections.singletonList(
                            RedactionLevel.builder()
                                    .entityName(EntityType.NAME)
                                    .redactionType(RedactionType.DEFAULT)
                                    .build()))
                    .build());
} catch (SkyflowException e) {
    System.err.println("Error during reidentifyString: [" + e.getHttpCode() + "] " + e.getMessage()
            + " (requestId=" + e.getRequestId() + ")");
}
```

```json
{
  "error": {
    "grpc_code": 3,
    "http_code": 400,
    "message": "ReidentifyStringRequestV2 failed. redaction_type in redaction_level[0] must be REDACTED, MASKED, or PLAIN_TEXT",
    "http_status": "Bad Request",
    "details": []
  }
}
```

A `deidentifyFile` run that was accepted but failed while processing does not throw: `getStatus()` is `FAILED` and `getMessage()` carries the detail.

See the samples [DeidentifyStringSample.java](samples/src/main/java/com/example/detect/DeidentifyStringSample.java), [DeidentifyFileSample.java](samples/src/main/java/com/example/detect/DeidentifyFileSample.java), [DeidentifyFileAsyncSample.java](samples/src/main/java/com/example/detect/DeidentifyFileAsyncSample.java), [ReidentifyStringSample.java](samples/src/main/java/com/example/detect/ReidentifyStringSample.java), [ReidentifyFileSample.java](samples/src/main/java/com/example/detect/ReidentifyFileSample.java), [GetRunSample.java](samples/src/main/java/com/example/detect/GetRunSample.java) and [CheckGuardrailsSample.java](samples/src/main/java/com/example/detect/CheckGuardrailsSample.java).

# Connections

Skyflow Connections is a gateway service that uses tokenization to securely send and receive data between your systems and first- or third-party services. The [connections](https://github.com/skyflowapi/skyflow-java/tree/main/src/main/java/com/skyflow/vault/connection) module invokes both inbound and/or outbound connections.

- **Inbound connections**: Act as intermediaries between your client and server, tokenizing sensitive data before it reaches your backend, ensuring downstream services handle only tokenized data.
- **Outbound connections**: Enable secure extraction of data from the vault and transfer it to third-party services via your backend server, such as processing checkout or card issuance flows.

## ConnectionController

`ConnectionController` is the class returned by `skyflowClient.connection()` and `skyflowClient.connection(connectionId)`. All connection operations are called on this object.

```java
// Uses the default (first configured) connection
ConnectionController connection = skyflowClient.connection();

// Uses a specific connection by ID
ConnectionController connection = skyflowClient.connection("<CONNECTION_ID>");
```

**Methods:**

| Method | Parameters | Returns | Description |
|--------|-----------|---------|-------------|
| `invoke(InvokeConnectionRequest)` | [`InvokeConnectionRequest`](../docs/api_reference.md#invokeconnectionrequest) | [`InvokeConnectionResponse`](../docs/api_reference.md#invokeconnectionresponse) | Invoke an inbound or outbound connection |

## Invoke a connection

To invoke a connection, use the `invoke` method of the Skyflow client.

### Construct an invoke connection request

```java
import com.skyflow.enums.RequestMethod;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.connection.InvokeConnectionRequest;
import com.skyflow.vault.connection.InvokeConnectionResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * This example demonstrates how to invoke an external connection using the Skyflow SDK, along with corresponding InvokeConnectionRequest schema.
 *
 */
public class InvokeConnectionSchema {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Define the request body parameters
            // These are the values you want to send in the request body
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("<COLUMN_NAME_1>", "<COLUMN_VALUE_1>");
            requestBody.put("<COLUMN_NAME_2>", "<COLUMN_VALUE_2>");

            // Step 2: Define the request headers
            // Add any required headers that need to be sent with the request
            Map<String, String> requestHeaders = new HashMap<>();
            requestHeaders.put("<HEADER_NAME_1>", "<HEADER_VALUE_1>");
            requestHeaders.put("<HEADER_NAME_2>", "<HEADER_VALUE_2>");

            // Step 3: Define the path parameters
            // Path parameters are part of the URL and typically used in RESTful APIs
            Map<String, String> pathParams = new HashMap<>();
            pathParams.put("<YOUR_PATH_PARAM_KEY_1>", "<YOUR_PATH_PARAM_VALUE_1>");
            pathParams.put("<YOUR_PATH_PARAM_KEY_2>", "<YOUR_PATH_PARAM_VALUE_2>");

            // Step 4: Define the query parameters
            // Query parameters are included in the URL after a '?' and are used to filter or modify the response
            Map<String, String> queryParams = new HashMap<>();
            queryParams.put("<YOUR_QUERY_PARAM_KEY_1>", "<YOUR_QUERY_PARAM_VALUE_1>");
            queryParams.put("<YOUR_QUERY_PARAM_KEY_2>", "<YOUR_QUERY_PARAM_VALUE_2>");

            // Step 5: Build the InvokeConnectionRequest using the provided parameters
            InvokeConnectionRequest invokeConnectionRequest = InvokeConnectionRequest.builder()
                    .method(RequestMethod.POST) // The HTTP method to use for the request (POST in this case)
                    .requestBody(requestBody)   // The body of the request
                    .requestHeaders(requestHeaders) // The headers to include in the request
                    .pathParams(pathParams)    // The path parameters for the URL
                    .queryParams(queryParams) // The query parameters to append to the URL
                    .build();

            // Step 6: Invoke the connection using the request
            // Replace "<CONNECTION_ID>" with the actual connection ID you are using
            InvokeConnectionResponse invokeConnectionResponse = skyflowClient.connection("<CONNECTION_ID>").invoke(invokeConnectionRequest);

            // Step 7: Print the response from the invoked connection
            // This response contains the result of the request sent to the external system
            System.out.println(invokeConnectionResponse);

        } catch (SkyflowException e) {
            // Step 8: Handle any exceptions that occur during the connection invocation
            System.out.println("Error occurred: ");
            e.printStackTrace(); // Print the exception stack trace for debugging
        }
    }
}
```

`method` accepts any [`RequestMethod`](../docs/api_reference.md#requestmethod) value (`GET`, `POST`, `PUT`, `PATCH`, `DELETE`). See [`InvokeConnectionRequest`](../docs/api_reference.md#invokeconnectionrequest) in the API Reference for all builder options.

**pathParams, queryParams, requestHeader, requestBody** are the JSON objects represented as HashMaps, that will be sent through the connection integration url.

**Timeouts:** each connection call waits at most 60 seconds to connect and at most 60 seconds between reads of the response. If the call takes longer, it fails with a `SkyflowException`. To change either limit for one connection, set `connectTimeout` or `readTimeout` (in seconds) on its `ConnectionConfig`. The read timeout limits the gap between reads, not the whole call, so a response that keeps arriving can take longer. Each value must be a positive number of seconds. An `updateConnectionConfig` call that leaves a timeout unset keeps the earlier value.

### An [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/connection/InvokeConnectionExample.java) of invokeConnection

```java
import com.skyflow.Skyflow;
import com.skyflow.config.ConnectionConfig;
import com.skyflow.config.Credentials;
import com.skyflow.enums.LogLevel;
import com.skyflow.enums.RequestMethod;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.connection.InvokeConnectionRequest;
import com.skyflow.vault.connection.InvokeConnectionResponse;

import java.util.HashMap;
import java.util.Map;

/**
 * This example demonstrates how to invoke an external connection using the Skyflow SDK.
 * It configures a connection, sets up the request, and sends a POST request to the external service.
 *
 * 1. Initialize Skyflow client with connection details.
 * 2. Define the request body, headers, and method.
 * 3. Execute the connection request.
 * 4. Print the response from the invoked connection.
 */
public class InvokeConnectionExample {
    public static void main(String[] args) {
        try {
		// Initialize Skyflow client
            // Step 1: Set up credentials and connection configuration
            // Load credentials from a JSON file (you need to provide the correct path)
            Credentials credentials = new Credentials();
            credentials.setPath("/path/to/credentials.json");

            // Define the connection configuration (URL and credentials)
            ConnectionConfig connectionConfig = new ConnectionConfig();
            connectionConfig.setConnectionId("<CONNECTION_ID>");  // Replace with actual connection ID
            connectionConfig.setConnectionUrl("https://connection.url.com"); // Replace with actual connection URL
            connectionConfig.setCredentials(credentials); // Set credentials for the connection
            connectionConfig.setReadTimeout(120); // Optional: seconds to wait for each read of the response (default 60)

            // Initialize the Skyflow client with the connection configuration
            Skyflow skyflowClient = Skyflow.builder()
                    .setLogLevel(LogLevel.DEBUG)  // Set log level to DEBUG for detailed logs
                    .addConnectionConfig(connectionConfig)  // Add connection configuration to client
                    .build();  // Build the Skyflow client instance

            // Step 2: Define the request body and headers
            // Map for request body parameters
            Map<String, String> requestBody = new HashMap<>();
            requestBody.put("card_number", "4337-1696-5866-0865");  // Example card number
            requestBody.put("ssn", "524-41-4248");  // Example SSN

            // Map for request headers
            Map<String, String> requestHeaders = new HashMap<>();
            requestHeaders.put("Content-Type", "application/json");  // Set content type for the request

            // Step 3: Build the InvokeConnectionRequest with required parameters
            // Set HTTP method to POST, include the request body and headers
            InvokeConnectionRequest invokeConnectionRequest = InvokeConnectionRequest.builder()
                    .method(RequestMethod.POST)  // HTTP POST method
                    .requestBody(requestBody)  // Add request body parameters
                    .requestHeaders(requestHeaders)  // Add headers
                    .build();  // Build the request

            // Step 4: Invoke the connection and capture the response
            // Replace "<CONNECTION_ID>" with the actual connection ID
            InvokeConnectionResponse invokeConnectionResponse = skyflowClient.connection("<CONNECTION_ID>").invoke(invokeConnectionRequest);

            // Step 5: Print the response from the connection invocation
            System.out.println(invokeConnectionResponse);  // Print the response to the console

        } catch (SkyflowException e) {
            // Step 6: Handle any exceptions that occur during the connection invocation
            System.out.println("Error occurred: ");
            e.printStackTrace();  // Print the exception stack trace for debugging
        }
    }
}
```

Sample response:

```json
{
  "data": {
    "card_number": "4337-1696-5866-0865",
    "ssn": "524-41-4248"
  },
  "metadata": {
    "requestId": "4a3453b5-7aa4-4373-98d7-cf102b1f6f97"
  }
}
```

# Authenticate with bearer tokens

This section covers methods for generating and managing tokens to authenticate API calls:

- **Generate a bearer token**:  
  Enable the creation of bearer tokens using service account credentials. These tokens, valid for 60 minutes, provide secure access to Vault services and management APIs based on the service account's permissions. Use this for general API calls when you only need basic authentication without additional context or role-based restrictions.
- **Generate a bearer token with context**:  
  Support embedding context values into bearer tokens, enabling dynamic access control and the ability to track end-user identity. These tokens include context claims and allow flexible authorization for Vault services. Use this when policies depend on specific contextual attributes or when tracking end-user identity is required.
- **Generate a scoped bearer token**:  
  Facilitate the creation of bearer tokens with role-specific access, ensuring permissions are limited to the operations allowed by the designated role. This is particularly useful for service accounts with multiple roles. Use this to enforce fine-grained role-based access control, ensuring tokens only grant permissions for a specific role.
- **Generate signed data tokens**:  
  Add an extra layer of security by digitally signing data tokens with the service account's private key. These signed tokens can be securely detokenized, provided the necessary bearer token and permissions are available. Use this to add cryptographic protection to sensitive data, enabling secure detokenization with verified integrity and authenticity.

## Generate a bearer token

The [Service Account](https://github.com/skyflowapi/skyflow-java/tree/main/src/main/java/com/skyflow/serviceaccount/util) Java module generates service account tokens using a service account credentials file, which is provided when a service account is created. The tokens generated by this module are valid for 60 minutes and can be used to make API calls to the [Data](https://docs.skyflow.com/record/) and [Management](https://docs.skyflow.com/management/) APIs, depending on the permissions assigned to the service account.

The `BearerToken` utility class generates bearer tokens using a credentials JSON file. Alternatively, you can pass the credentials as a string.

[Example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/BearerTokenGenerationExample.java):

```java
/**
 * Example program to generate a Bearer Token using Skyflow's BearerToken utility.
 * The token can be generated in two ways:
 * 1. Using the file path to a credentials.json file.
 * 2. Using the JSON content of the credentials file as a string.
 */
public class BearerTokenGenerationExample {
    public static void main(String[] args) {
        // Variable to store the generated token
        String token = null;

        // Example 1: Generate Bearer Token using a credentials.json file
        try {
            // Specify the full file path to the credentials.json file
            String filePath = "<YOUR_CREDENTIALS_FILE_PATH>";

            // Check if the token is either not initialized or has expired
            if (Token.isExpired(token)) {
                // Create a BearerToken object using the credentials file
                BearerToken bearerToken = BearerToken.builder()
                        .setCredentials(new File(filePath)) // Set credentials from the file path
                        .build();

                // Generate a new Bearer Token
                token = bearerToken.getBearerToken();
            }

            // Print the generated Bearer Token to the console
            System.out.println("Generated Bearer Token (from file): " + token);
        } catch (SkyflowException e) {
            // Handle any exceptions encountered during the token generation process
            e.printStackTrace();
        }

        // Example 2: Generate Bearer Token using the credentials JSON as a string
        try {
            // Provide the credentials JSON content as a string
            String fileContents = "<YOUR_CREDENTIALS_FILE_CONTENTS_AS_STRING>";

            // Check if the token is either not initialized or has expired
            if (Token.isExpired(token)) {
                // Create a BearerToken object using the credentials string
                BearerToken bearerToken = BearerToken.builder()
                        .setCredentials(fileContents) // Set credentials from the string
                        .build();

                // Generate a new Bearer Token
                token = bearerToken.getBearerToken();
            }

            // Print the generated Bearer Token to the console
            System.out.println("Generated Bearer Token (from string): " + token);
        } catch (SkyflowException e) {
            // Handle any exceptions encountered during the token generation process
            e.printStackTrace();
        }
    }
}
```

## Generate bearer tokens with context

**Context-aware authorization** embeds context values into a bearer token during its generation so you can reference those values in your policies. This enables more flexible access controls, such as helping you track end-user identity when making API calls using service accounts, and facilitates using signed data tokens during detokenization.

A service account with the `context_id` identifier generates bearer tokens containing context information, represented as a JWT claim in a Skyflow-generated bearer token. Tokens generated from such service accounts include a `context_identifier` claim, are valid for 60 minutes, and can be used to make API calls to the Data and Management APIs, depending on the service account's permissions.

The `setCtx()` method accepts either a **String** or a **`Map<String, Object>`**:

**String context** — use when your policy references a single context value:

```java
BearerToken token = BearerToken.builder()
        .setCredentials(new File(filePath))
        .setCtx("user_12345")
        .build();
```

**JSON object context** — use when your policy needs multiple context values for conditional data access. Each key in the `Map` maps to a Skyflow CEL policy variable under `request.context.*`:

```java
Map<String, Object> ctx = new HashMap<>();
ctx.put("role", "admin");
ctx.put("department", "finance");
ctx.put("user_id", "user_12345");

BearerToken token = BearerToken.builder()
        .setCredentials(new File(filePath))
        .setCtx(ctx)
        .build();
```

With the map above, your Skyflow policies can reference `request.context.role`, `request.context.department`, and `request.context.user_id` to make conditional access decisions.

You can also set context on `Credentials` for automatic token generation:

```java
// String context
Credentials credentials = new Credentials();
credentials.setPath("path/to/credentials.json");
credentials.setContext("user_12345");

// Map context
Map<String, Object> ctx = new HashMap<>();
ctx.put("role", "admin");
ctx.put("department", "finance");
credentials.setContext(ctx);
```

> **Note:** `getContext()` returns `Object` — callers should use `instanceof` if they need to inspect the type.

Context map keys must contain only alphanumeric characters and underscores (`[a-zA-Z0-9_]`). Invalid keys will throw a `SkyflowException`.

[Full example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/BearerTokenGenerationWithContextExample.java)

See Skyflow's [context-aware authorization](https://docs.skyflow.com) and [conditional data access](https://docs.skyflow.com) docs for policy variable syntax like `request.context.*`.

## Generate scoped bearer tokens

A service account with multiple roles can generate bearer tokens with access limited to a specific role by specifying the appropriate `roleID`. This can be used to limit access to specific roles for services with multiple responsibilities, such as segregating access for billing and analytics. The generated bearer tokens are valid for 60 minutes and can only execute operations permitted by the permissions associated with the designated role.

[Example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/ScopedTokenGenerationExample.java):

```java
import com.skyflow.errors.SkyflowException;
import com.skyflow.serviceaccount.util.BearerToken;

import java.io.File;
import java.util.ArrayList;

/**
 * Example program to generate a Scoped Token using Skyflow's BearerToken utility.
 * The token is generated by providing the file path to the credentials.json file
 * and specifying roles associated with the token.
 */
public class ScopedTokenGenerationExample {
    public static void main(String[] args) {
        // Variable to store the generated scoped token
        String scopedToken = null;

        // Example: Generate Scoped Token by specifying the credentials.json file path
        try {
            // Create a list of roles that the generated token will be scoped to
            ArrayList<String> roles = new ArrayList<>();
            roles.add("ROLE_ID"); // Add a specific role to the list (e.g., "ROLE_ID")

            // Specify the full file path to the service account's credentials.json file
            String filePath = "<YOUR_CREDENTIALS_FILE_PATH>";

            // Create a BearerToken object using the credentials file and associated roles
            BearerToken bearerToken = BearerToken.builder()
                    .setCredentials(new File(filePath)) // Set credentials using the credentials.json file
                    .setRoles(roles) // Set the roles that the token should be scoped to
                    .build(); // Build the BearerToken object

            // Retrieve the generated scoped token
            scopedToken = bearerToken.getBearerToken();

            // Print the generated scoped token to the console
            System.out.println(scopedToken);
        } catch (SkyflowException e) {
            // Handle exceptions that may occur during token generation
            e.printStackTrace();
        }
    }
}
```

Notes:

- You can pass either the file path of a service account key credentials file or the service account key credentials as a string to the `setCredentials` method of the `BearerTokenBuilder` class.
- If both a file path and a string are provided, the last method used takes precedence.
- To generate multiple bearer tokens concurrently using threads, refer to the following [example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/BearerTokenGenerationUsingThreadsExample.java).

## Generate Signed Data Tokens

Skyflow generates data tokens when sensitive data is inserted into the vault. These data tokens can be digitally signed
with the private key of the service account credentials, which adds an additional layer of protection. Signed tokens can
be detokenized by passing the signed data token and a bearer token generated from service account credentials. The
service account must have appropriate permissions and context to detokenize the signed data tokens.

The `setCtx()` method on `SignedDataTokensBuilder` also accepts either a **String** or a **`Map<String, Object>`**, using the same format as bearer tokens:

```java
// String context
SignedDataTokens signedToken = SignedDataTokens.builder()
        .setCredentials(new File(filePath))
        .setCtx("user_12345")
        .setTimeToLive(30)
        .setDataTokens(dataTokens)
        .build();

// JSON object context
Map<String, Object> ctx = new HashMap<>();
ctx.put("role", "analyst");
ctx.put("department", "research");

SignedDataTokens signedToken = SignedDataTokens.builder()
        .setCredentials(new File(filePath))
        .setCtx(ctx)
        .setTimeToLive(30)
        .setDataTokens(dataTokens)
        .build();
```

[Full example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/SignedTokenGenerationExample.java)

Response:

```json
[
  {
    "dataToken": "5530-4316-0674-5748",
    "signedDataToken": "signed_token_eyJhbGciOiJSUzI1NiJ9.eyJpc3MiOiJzLCpZjA"
  }
]
```

Notes:

- You can provide either the file path to a service account key credentials file or the service account key credentials as a string to the `setCredentials` method of the `SignedDataTokensBuilder` class.
- If both a file path and a string are passed to the `setCredentials` method, the most recently specified input takes precedence.
- The `time-to-live` (TTL) value should be specified in seconds.
- By default, the TTL value is set to 60 seconds.

## Bearer token expiry edge case
When you use bearer tokens for authentication and API requests in SDKs, there's the potential for a token to expire after the token is verified as valid but before the actual API call is made, causing the request to fail unexpectedly due to the token's expiration. An error from this edge case would look something like this:

```txt
message: Authentication failed. Bearer token is expired. Use a valid bearer token. See https://docs.skyflow.com/api-authentication/
```

If you encounter this kind of error, retry the request. During the retry, the SDK detects that the previous bearer token has expired and generates a new one for the current and subsequent requests.

#### [Example](https://github.com/skyflowapi/skyflow-java/blob/main/samples/src/main/java/com/example/serviceaccount/BearerTokenExpiryExample.java):

```java
package com.example.serviceaccount;

import com.skyflow.Skyflow;
import com.skyflow.config.Credentials;
import com.skyflow.config.VaultConfig;
import com.skyflow.enums.Env;
import com.skyflow.enums.LogLevel;
import com.skyflow.enums.RedactionType;
import com.skyflow.errors.SkyflowException;
import com.skyflow.vault.tokens.DetokenizeRequest;
import com.skyflow.vault.tokens.DetokenizeResponse;
import io.github.cdimascio.dotenv.Dotenv;
import java.util.ArrayList;

/**
 * This example demonstrates how to configure and use the Skyflow SDK
 * to detokenize sensitive data stored in a Skyflow vault.
 * It includes setting up credentials, configuring the vault, and
 * making a detokenization request. The code also implements a retry
 * mechanism to handle unauthorized access errors (HTTP 401).
 */
public class DetokenizeExample {
    public static void main(String[] args) {
        try {
            // Setting up credentials for accessing the Skyflow vault
            Credentials vaultCredentials = new Credentials();
            vaultCredentials.setCredentialsString("<YOUR_CREDENTIALS_STRING>");

            // Configuring the Skyflow vault with necessary details
            VaultConfig vaultConfig = new VaultConfig();
            vaultConfig.setVaultId("<YOUR_VAULT_ID>"); // Vault ID
            vaultConfig.setClusterId("<YOUR_CLUSTER_ID>"); // Cluster ID
            vaultConfig.setEnv(Env.PROD); // Environment (e.g., DEV, PROD)
            vaultConfig.setCredentials(vaultCredentials); // Setting credentials

            // Creating a Skyflow client instance with the configured vault
            Skyflow skyflowClient = Skyflow.builder()
                    .setLogLevel(LogLevel.ERROR) // Setting log level to ERROR
                    .addVaultConfig(vaultConfig) // Adding vault configuration
                    .build();

            // Attempting to detokenize data using the Skyflow client
            try {
                detokenizeData(skyflowClient);
            } catch (SkyflowException e) {
                // Retry detokenization if the error is due to unauthorized access (HTTP 401)
                if (e.getHttpCode() == 401) {
                    detokenizeData(skyflowClient);
                } else {
                    // Rethrow the exception for other error codes
                    throw e;
                }
            }
        } catch (SkyflowException e) {
            // Handling any exceptions that occur during the process
            System.out.println("An error occurred: " + e.getMessage());
        }
    }

    /**
     * Method to detokenize data using the Skyflow client.
     * It sends a detokenization request with a list of tokens and prints the response.
     *
     * @param skyflowClient The Skyflow client instance used for detokenization.
     * @throws SkyflowException If an error occurs during the detokenization process.
     */
    public static void detokenizeData(Skyflow skyflowClient) throws SkyflowException {
        // Creating a list of tokens to be detokenized
        ArrayList<String> tokenList = new ArrayList<>();
        tokenList.add("<YOUR_TOKEN_VALUE_1>"); // First token
        tokenList.add("<YOUR_TOKEN_VALUE_2>"); // Second token

        // Building a detokenization request with the token list and configuration
        DetokenizeRequest detokenizeRequest = DetokenizeRequest.builder()
                .tokens(tokenList) // Adding tokens to the request
                .continueOnError(false) // Stop on error
                .redactionType(RedactionType.PLAIN_TEXT) // Redaction type (e.g., PLAIN_TEXT)
                .build();

        // Sending the detokenization request and receiving the response
        DetokenizeResponse detokenizeResponse = skyflowClient.vault().detokenize(detokenizeRequest);

        // Printing the detokenized response
        System.out.println(detokenizeResponse);
    }
}
```

# Client Management

After the `Skyflow` client is built you can add, retrieve, update, or remove vault and connection configurations at runtime — without rebuilding the client.

## Vault configuration management

```java
import com.skyflow.config.VaultConfig;

// Add a new vault at runtime
skyflowClient.addVaultConfig(newVaultConfig);

// Retrieve the config for a specific vault
VaultConfig config = skyflowClient.getVaultConfig("<VAULT_ID>");

// Update an existing vault config (match by vaultId)
skyflowClient.updateVaultConfig(updatedVaultConfig);

// Remove a vault from the client
skyflowClient.removeVaultConfig("<VAULT_ID>");
```

## Connection configuration management

```java
import com.skyflow.config.ConnectionConfig;

// Add a new connection at runtime
skyflowClient.addConnectionConfig(newConnectionConfig);

// Retrieve the config for a specific connection
ConnectionConfig config = skyflowClient.getConnectionConfig("<CONNECTION_ID>");

// Update an existing connection config (match by connectionId).
// Fields left unset (URL, credentials, connectTimeout, readTimeout) keep their earlier values.
skyflowClient.updateConnectionConfig(updatedConnectionConfig);

// Remove a connection from the client
skyflowClient.removeConnectionConfig("<CONNECTION_ID>");
```

## Credentials and log level management

```java
// Replace the Skyflow-level credentials used when vault/connection configs
// do not specify their own credentials
skyflowClient.updateSkyflowCredentials(newCredentials);

// Update the log level after the client has been built
skyflowClient.updateLogLevel(LogLevel.DEBUG);

// Read the current log level
LogLevel currentLevel = skyflowClient.getLogLevel();
```

**Client management method reference:**

| Method | Returns | Description |
|--------|---------|-------------|
| `addVaultConfig(VaultConfig)` | `Skyflow` | Add a vault configuration |
| `getVaultConfig(String vaultId)` | `VaultConfig` | Retrieve a vault configuration by ID |
| `updateVaultConfig(VaultConfig)` | `Skyflow` | Replace a vault configuration (matched by `vaultId`) |
| `removeVaultConfig(String vaultId)` | `Skyflow` | Remove a vault configuration |
| `addConnectionConfig(ConnectionConfig)` | `Skyflow` | Add a connection configuration |
| `getConnectionConfig(String connectionId)` | `ConnectionConfig` | Retrieve a connection configuration by ID |
| `updateConnectionConfig(ConnectionConfig)` | `Skyflow` | Replace a connection configuration |
| `removeConnectionConfig(String connectionId)` | `Skyflow` | Remove a connection configuration |
| `updateSkyflowCredentials(Credentials)` | `Skyflow` | Replace the client-level credentials |
| `updateLogLevel(LogLevel)` | `Skyflow` | Change the log level after initialization |
| `getLogLevel()` | `LogLevel` | Return the current log level |

All mutating methods return the `Skyflow` instance for chaining and throw `SkyflowException` on validation errors.

# Error Handling

The SDK uses `SkyflowException` for all errors — both client-side validation errors and server-side API errors.

## Catching SkyflowException

Wrap SDK calls in a `try/catch` block and catch `SkyflowException` to handle Skyflow-specific errors separately from unexpected exceptions:

```java
import com.skyflow.errors.SkyflowException;

try {
    InsertResponse response = skyflowClient.vault().insert(insertRequest);
} catch (SkyflowException e) {
    System.err.println("Skyflow error:");
    System.err.println("  HTTP code : " + e.getHttpCode());
    System.err.println("  Message   : " + e.getMessage());
    System.err.println("  Request ID: " + e.getRequestId());
    System.err.println("  Details   : " + e.getDetails());
} catch (Exception e) {
    System.err.println("Unexpected error: " + e.getMessage());
}
```

## SkyflowException properties

| Property | Method | Description |
|---|---|---|
| HTTP status code | `getHttpCode()` | Integer status code (e.g. `400`, `404`, `500`). |
| Message | `getMessage()` | Human-readable description of the error. |
| HTTP status string | `getHttpStatus()` | Status string from the server (e.g. `"BAD_REQUEST"`). |
| gRPC code | `getGrpcCode()` | gRPC status code from the server. |
| Request ID | `getRequestId()` | The `x-request-id` header — useful for support escalations. |
| Details | `getDetails()` | `JsonArray` of additional error context from the server. Empty array for validation errors, `null` if the server response omitted the field. |

**Validation errors** (missing table name, empty token list, etc.) are thrown before any network call:
- `httpCode` is always `400`
- `requestId` and `grpcCode` are `null`
- `details` is an empty array

**API errors** are returned by the Skyflow server and have all fields populated from the response body and headers.

# Logging

The SDK provides logging with Java's built-in logging library. By default, the SDK's logging level is set to `LogLevel.ERROR`. This can be changed using the `setLogLevel(logLevel)` method, as shown below:

Currently, the following five log levels are supported:

- `DEBUG`**:**  
  When `LogLevel.DEBUG` is passed, logs at all levels will be printed (DEBUG, INFO, WARN, ERROR).
- `INFO`**:**  
  When `LogLevel.INFO` is passed, INFO logs for every event that occurs during SDK flow execution will be printed, along with WARN and ERROR logs.
- `WARN`**:**  
  When `LogLevel.WARN` is passed, only WARN and ERROR logs will be printed.
- `ERROR`**:**  
  When `LogLevel.ERROR` is passed, only ERROR logs will be printed.
- `OFF`**:**  
  `LogLevel.OFF` can be used to turn off all logging from the Skyflow Java SDK.

**Note:** The ranking of logging levels is as follows: `DEBUG` \< `INFO` \< `WARN` \< `ERROR` \< `OFF`.

```java
import com.skyflow.Skyflow;
import com.skyflow.config.Credentials;
import com.skyflow.config.VaultConfig;
import com.skyflow.enums.Env;
import com.skyflow.enums.LogLevel;
import com.skyflow.errors.SkyflowException;

/**
 * This example demonstrates how to configure the Skyflow client with custom log levels
 * and authentication credentials (either token, credentials string, or other methods).
 * It also shows how to configure a vault connection using specific parameters.
 *
 * 1. Set up credentials with a Bearer token or credentials string.
 * 2. Define the Vault configuration.
 * 3. Build the Skyflow client with the chosen configuration and set log level.
 * 4. Example of changing the log level from ERROR (default) to INFO.
 */
public class ChangeLogLevel {
    public static void main(String[] args) throws SkyflowException {
        // Step 1: Set up credentials - either pass token or use credentials string
        // In this case, we are using a Bearer token for authentication
        Credentials credentials = new Credentials();
        credentials.setToken("<BEARER_TOKEN>"); // Replace with actual Bearer token

        // Step 2: Define the Vault configuration
        // Configure the vault with necessary details like vault ID, cluster ID, and environment
        VaultConfig config = new VaultConfig();
        config.setVaultId("<VAULT_ID>");      // Replace with actual Vault ID (primary vault)
        config.setClusterId("<CLUSTER_ID>");  // Replace with actual Cluster ID (from vault URL)
        config.setEnv(Env.PROD);              // Set the environment (default is PROD)
        config.setCredentials(credentials);   // Set credentials for the vault (either token or credentials)

        // Step 3: Define additional Skyflow credentials (optional, if needed for credentials string)
        // Create a JSON object to hold your Skyflow credentials
        JsonObject credentialsObject = new JsonObject();
        credentialsObject.addProperty("clientId", "<YOUR_CLIENT_ID>");     // Replace with your client ID
        credentialsObject.addProperty("clientName", "<YOUR_CLIENT_NAME>"); // Replace with your client name
        credentialsObject.addProperty("tokenUri", "<YOUR_TOKEN_URI>");    // Replace with your token URI
        credentialsObject.addProperty("keyId", "<YOUR_KEY_ID>");          // Replace with your key ID
        credentialsObject.addProperty("privateKey", "<YOUR_PRIVATE_KEY>"); // Replace with your private key

        // Convert the credentials object to a string format to be used for generating a Bearer Token
        Credentials skyflowCredentials = new Credentials();
        skyflowCredentials.setCredentialsString(credentialsObject.toString()); // Set credentials string

        // Step 4: Build the Skyflow client with the chosen configuration and log level
        Skyflow skyflowClient = Skyflow.builder()
                .addVaultConfig(config)                    // Add the Vault configuration
                .addSkyflowCredentials(skyflowCredentials) // Use Skyflow credentials if no token is passed
                .setLogLevel(LogLevel.INFO)                // Set log level to INFO (default is ERROR)
                .build();  // Build the Skyflow client

        // Now, the Skyflow client is ready to use with the specified log level and credentials
        System.out.println("Skyflow client has been successfully configured with log level: INFO.");
    }
}
```

# Reporting a Vulnerability

If you discover a potential security issue in this project, please reach out to us at **security@skyflow.com**. Please do not create public GitHub issues or Pull Requests, as malicious actors could potentially view them.
