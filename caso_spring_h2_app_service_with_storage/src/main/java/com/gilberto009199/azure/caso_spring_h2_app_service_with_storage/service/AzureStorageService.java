package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service;

import java.io.ByteArrayInputStream;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.sas.BlobSasPermission;
import com.azure.storage.blob.sas.BlobServiceSasSignatureValues;
import com.azure.storage.common.sas.SasProtocol;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.exceptions.InvalidPhotoException;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.PendingUpload;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.UploadTicket;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@Slf4j
public class AzureStorageService {
    private final String applicationConnectionString;
    private final String directUploadConnectionString;
    private final String containerName;
    private final ConcurrentMap<UUID, PendingUpload> pending = new ConcurrentHashMap<>();

    public AzureStorageService(@Value("${azure.storage.application-connection-string}") String applicationConnectionString,
                               @Value("${azure.storage.direct-upload-connection-string}") String directUploadConnectionString,
                               @Value("${azure.storage.container-name}") String containerName) {
        this.applicationConnectionString = applicationConnectionString;
        this.directUploadConnectionString = directUploadConnectionString;
        this.containerName = containerName;
    }

    public UploadTicket prepareDirectUpload(String description, String filename, long size) {
        if (size <= 0 || size > PhotoService.MAX_FILE_SIZE) {
            throw new InvalidPhotoException("A foto deve ter entre 1 byte e 10 MB.");
        }
        String extension = PhotoService.extensionOf(filename);
        OffsetDateTime expiry = OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10);
        DirectUploadTarget target = createUploadTarget(extension, expiry);
        UUID id = UUID.randomUUID();
        pending.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(Instant.now()));
        pending.put(id, new PendingUpload(description, filename, target.uriBlob(), expiry.toInstant()));
        return new UploadTicket(id, target.uploadUrl(), expiry.toInstant());
    }

    public PendingUpload consumeDirectUpload(UUID id) {
        PendingUpload upload = pending.remove(id);
        if (upload == null || !upload.expiresAt().isAfter(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Upload inválido ou expirado.");
        }
        return upload;
    }


    public String upload(byte[] bytes, String extension, String contentType) {
        BlobContainerClient container = container();
        container.createIfNotExists();
        BlobClient blob = container.getBlobClient(UUID.randomUUID() + "." + extension);
        blob.upload(new ByteArrayInputStream(bytes), bytes.length);
        try {
            blob.setHttpHeaders(new BlobHttpHeaders().setContentType(contentType));
        } catch (RuntimeException ex) {
            try {
                blob.deleteIfExists();
            } catch (RuntimeException cleanup) {
                log.error("Não foi possível remover o blob após falha no upload: {}",
                        cleanup.getClass().getSimpleName());
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
        return blob.getBlobUrl().split("\\?", 2)[0];
    }

    public byte[] download(String uriBlob) {
        return blob(uriBlob).downloadContent().toBytes();
    }

    public DirectUploadTarget createUploadTarget(String extension, OffsetDateTime expiresAt) {
        if (directUploadConnectionString.isBlank()) {
            throw new IllegalStateException("AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING não configurada.");
        }
        try {
            StorageSharedKeyCredential.fromConnectionString(directUploadConnectionString);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(
                    "AZURE_STORAGE_DIRECT_UPLOAD_CONNECTION_STRING deve conter AccountName e AccountKey.");
        }
        BlobContainerClient container = new BlobServiceClientBuilder()
                .connectionString(directUploadConnectionString).buildClient().getBlobContainerClient(containerName);
        container.createIfNotExists();
        BlobClient blob = container.getBlobClient(UUID.randomUUID() + "." + extension);
        String uri = blob.getBlobUrl().split("\\?", 2)[0];
        BlobServiceSasSignatureValues values = new BlobServiceSasSignatureValues(
                expiresAt, new BlobSasPermission().setCreatePermission(true))
                .setProtocol(SasProtocol.HTTPS_HTTP);
        return new DirectUploadTarget(uri, uri + "?" + blob.generateSas(values));
    }

    public byte[] downloadForValidation(String uriBlob, long maxSize) {
        BlobClient blob = blob(uriBlob);
        long length = blob.getProperties().getBlobSize();
        if (length <= 0 || length > maxSize) {
            throw new InvalidPhotoException("A foto deve ter entre 1 byte e 10 MB.");
        }
        return blob.downloadContent().toBytes();
    }

    public record DirectUploadTarget(String uriBlob, String uploadUrl) {
    }

    public void delete(String uriBlob) {
        blob(uriBlob).deleteIfExists();
    }

    private BlobClient blob(String uriBlob) {
        return container().getBlobClient(uriBlob.substring(uriBlob.lastIndexOf('/') + 1));
    }

    private BlobContainerClient container() {
        if (applicationConnectionString.isBlank()) {
            throw new IllegalStateException("AZURE_STORAGE_APPLICATION_CONNECTION_STRING não configurada.");
        }
        return new BlobServiceClientBuilder().connectionString(applicationConnectionString).buildClient()
                .getBlobContainerClient(containerName);
    }
}
