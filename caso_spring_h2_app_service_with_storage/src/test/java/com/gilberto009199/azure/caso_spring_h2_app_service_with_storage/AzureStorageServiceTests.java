package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage;

import java.net.InetSocketAddress;
import java.net.URI;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.AzureStorageService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AzureStorageServiceTests {
    @Test
    void signsAnIndividualBlobForHttpsCreateOnly() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            exchange.sendResponseHeaders(201, -1);
            exchange.close();
        });
        server.start();
        try {
            String key = Base64.getEncoder().encodeToString(new byte[32]);
            String connection = "DefaultEndpointsProtocol=http;AccountName=testaccount;AccountKey=" + key
                    + ";BlobEndpoint=http://127.0.0.1:" + server.getAddress().getPort() + "/testaccount";
            AzureStorageService service = new AzureStorageService("", connection, "fotos");
            var target = service.createUploadTarget("png", OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10));
            URI upload = URI.create(target.uploadUrl());
            assertTrue(upload.getPath().endsWith(".png"));
            assertTrue(upload.getRawQuery().contains("sp=c"));
            assertTrue(upload.getRawQuery().contains("spr=https"));
            assertTrue(upload.getRawQuery().contains("sr=b"));
            assertTrue(upload.getRawQuery().contains("sig="));
            assertFalse(target.uriBlob().contains("?"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void applicationUploadDoesNotRequireSigningConnection() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            exchange.getRequestBody().readAllBytes();
            boolean settingHeaders = exchange.getRequestURI().getQuery().contains("comp=properties");
            exchange.sendResponseHeaders(settingHeaders ? 200 : 201, -1);
            exchange.close();
        });
        server.start();
        try {
            String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/testaccount";
            String connection = "BlobEndpoint=" + endpoint + ";SharedAccessSignature=sv=2023-11-03&sig=test";
            AzureStorageService service = new AzureStorageService(connection, "", "fotos");
            assertTrue(service.upload(new byte[] {1}, "png", "image/png").startsWith(endpoint + "/fotos/"));
            IllegalStateException error = assertThrows(IllegalStateException.class,
                    () -> service.createUploadTarget("png", OffsetDateTime.now().plusMinutes(10)));
            assertEquals("AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING não configurada.", error.getMessage());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void signingConnectionMustContainAnAccountKey() {
        AzureStorageService service = new AzureStorageService("",
                "BlobEndpoint=https://example.blob.core.windows.net/;SharedAccessSignature=sv=test&sig=test", "fotos");
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.createUploadTarget("png", OffsetDateTime.now().plusMinutes(10)));
        assertEquals("AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING deve conter AccountName e AccountKey.",
                error.getMessage());
    }
}
