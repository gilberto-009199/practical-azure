package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api;

import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.requests.DirectUploadRequest;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.requests.PhotoRequest;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses.DirectUploadResponse;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.api.responses.PhotoResponse;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.Photo;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.mappers.PhotoMapper;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.PhotoService;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.dtos.UploadTicket;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/photos")
@RequiredArgsConstructor
public class PhotoController {
    private final PhotoService service;
    private final PhotoMapper mapper;

    @GetMapping
    public List<PhotoResponse> list() {
        return service.findAll().stream().map(mapper::toResponse).toList();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoResponse> create(@Valid @ModelAttribute PhotoRequest request) throws IOException {
        Photo photo = service.create(mapper.toDomain(request), request.file());
        return ResponseEntity.created(URI.create("/api/photos/" + photo.id())).body(mapper.toResponse(photo));
    }

    @PostMapping("/direct-uploads")
    public ResponseEntity<DirectUploadResponse> prepareUpload(@Valid @RequestBody DirectUploadRequest request) {
        UploadTicket ticket =
                service.prepareDirectUpload(request.description(), request.filename(), request.size());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(mapper.toResponse(ticket));
    }

    @PostMapping("/direct-uploads/{id}/complete")
    public ResponseEntity<PhotoResponse> completeUpload(@PathVariable UUID id) throws IOException {
        Photo photo = service.completeDirectUpload(id);
        return ResponseEntity.created(URI.create("/api/photos/" + photo.id())).body(mapper.toResponse(photo));
    }

    @GetMapping("/{id}")
    public PhotoResponse get(@PathVariable Long id) {
        return mapper.toResponse(service.find(id));
    }

    @GetMapping("/{id}/content")
    public ResponseEntity<byte[]> content(@PathVariable Long id) {
        Photo photo = service.find(id);
        MediaType type = contentTypeOf(photo.uriBlob());
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.noStore())
                .header("X-Content-Type-Options", "nosniff").body(service.content(photo));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static MediaType contentTypeOf(String blobUri) {
        String path = URI.create(blobUri).getPath();
        String filename = path.substring(path.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT);
        return MediaTypeFactory.getMediaType(filename)
                .filter(type -> type.equals(MediaType.IMAGE_PNG) || type.equals(MediaType.IMAGE_JPEG))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Formato de foto não suportado."));
    }
}
