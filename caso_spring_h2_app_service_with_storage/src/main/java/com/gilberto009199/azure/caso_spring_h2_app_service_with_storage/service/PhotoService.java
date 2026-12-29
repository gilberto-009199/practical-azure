package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.Instant;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.Photo;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.valueobjects.Description;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.mappers.PhotoMapper;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.entities.PhotoEntity;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.repositories.PhotoRepository;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.exceptions.InvalidPhotoException;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.PendingUpload;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.UploadTicket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class PhotoService {

    private static final long MAX_PIXELS = 20_000_000;
    public static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private final PhotoRepository repository;
    private final PhotoMapper mapper;
    private final AzureStorageService storage;

    public List<Photo> findAll() {
        return repository.findAllByDeletedFalseOrderByCreatedAtDesc().stream().map(mapper::toDomain).toList();
    }

    public Photo create(Photo input, MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        String extension = validateImage(file.getOriginalFilename(), bytes);
        String contentType = extension.equals("png") ? MediaType.IMAGE_PNG_VALUE : MediaType.IMAGE_JPEG_VALUE;
        String uri = storage.upload(bytes, extension, contentType);
        return save(input.description(), uri);
    }

    public UploadTicket prepareDirectUpload(String description, String filename, long size) {
        Description validatedDescription = new Description(description);
        return storage.prepareDirectUpload(validatedDescription.value(), filename, size);
    }

    public Photo completeDirectUpload(UUID id) throws IOException {
        PendingUpload upload = storage.consumeDirectUpload(id);
        String uri = upload.uriBlob();
        Description description;
        try {
            description = new Description(upload.description());
            byte[] bytes = storage.downloadForValidation(uri, MAX_FILE_SIZE);
            validateImage(upload.filename(), bytes);
        } catch (IOException | RuntimeException ex) {
            try {
                storage.delete(uri);
            } catch (RuntimeException cleanup) {
                log.error("Não foi possível remover o blob inválido: {}", cleanup.getClass().getSimpleName());
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
        return save(description, uri);
    }

    private Photo save(Description description, String uri) {
        Photo photo = new Photo(null, description, Instant.now(), false, uri);
        try {
            return mapper.toDomain(repository.saveAndFlush(mapper.toEntity(photo)));
        } catch (RuntimeException ex) {
            try {
                storage.delete(uri);
            } catch (RuntimeException cleanup) {
                log.error("Não foi possível remover o blob após falha ao salvar a foto: {}",
                        cleanup.getClass().getSimpleName());
                ex.addSuppressed(cleanup);
            }
            throw ex;
        }
    }

    public Photo find(Long id) {
        return mapper.toDomain(findEntity(id));
    }

    public byte[] content(Photo photo) {
        return storage.download(photo.uriBlob());
    }

    public void delete(Long id) {
        PhotoEntity entity = findEntity(id);
        storage.delete(entity.getUriBlob());
        entity.setDeleted(true);
        repository.saveAndFlush(entity);
    }

    private PhotoEntity findEntity(Long id) {
        return repository.findByIdAndDeletedFalse(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Foto não encontrada."));
    }

    static String extensionOf(String filename) {
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        boolean png = name.endsWith(".png");
        boolean jpeg = name.endsWith(".jpg") || name.endsWith(".jpeg");
        if (!png && !jpeg) {
            throw new InvalidPhotoException("Selecione uma imagem JPG ou PNG válida.");
        }
        return png ? "png" : "jpg";
    }

    private String validateImage(String filename, byte[] bytes) throws IOException {
        String extension = extensionOf(filename);
        boolean png = extension.equals("png");
        boolean jpeg = !png;
        if (bytes.length == 0) {
            throw new InvalidPhotoException("Selecione uma imagem JPG ou PNG válida.");
        }
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidPhotoException("Selecione uma imagem JPG ou PNG válida.");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                String format = reader.getFormatName();
                if (!(png && format.equalsIgnoreCase("png") || jpeg && format.equalsIgnoreCase("jpeg"))
                        || (long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS
                        || reader.read(0) == null) {
                    throw new InvalidPhotoException("Selecione uma imagem JPG ou PNG válida de até 20 megapixels.");
                }
            } catch (IOException ex) {
                throw new InvalidPhotoException("Selecione uma imagem JPG ou PNG válida.", ex);
            } finally {
                reader.dispose();
            }
        }
        return extension;
    }
}
