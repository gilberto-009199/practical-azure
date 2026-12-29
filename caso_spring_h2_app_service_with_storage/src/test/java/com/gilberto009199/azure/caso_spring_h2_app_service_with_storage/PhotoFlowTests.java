package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import javax.imageio.ImageIO;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.database.repositories.PhotoRepository;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.AzureStorageService;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.service.exceptions.InvalidPhotoException;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;

@SpringBootTest
@AutoConfigureMockMvc
class PhotoFlowTests {
    private static final String URI = "https://example.blob.core.windows.net/fotos/photo.png";
    @Autowired MockMvc mvc;
    @Autowired PhotoRepository repository;
    @MockitoSpyBean AzureStorageService storage;
    byte[] image;

    @BeforeEach
    void setup() throws Exception {
        repository.deleteAll();
        doNothing().when(storage).delete(any());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "png", output);
        image = output.toByteArray();
    }

    @Test
    void createsListsDisplaysAndDeletesPhoto() throws Exception {
        doReturn(URI).when(storage).upload(any(), eq("png"), eq("image/png"));
        doReturn(image).when(storage).download(URI);
        String location = mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", image))
                        .param("description", "  Sol  "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Sol"))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get("/api/photos")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get(location + "/content")).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG)).andExpect(content().bytes(image));
        mvc.perform(delete(location)).andExpect(status().isNoContent());
        verify(storage).delete(URI);
        mvc.perform(get(location)).andExpect(status().isNotFound());
        mvc.perform(get("/api/photos")).andExpect(jsonPath("$", hasSize(0)));
        org.junit.jupiter.api.Assertions.assertTrue(repository.findAll().getFirst().isDeleted());
        org.junit.jupiter.api.Assertions.assertEquals("Sol", repository.findAll().getFirst().getDescription());
    }

    @Test
    void rejectsWrongOrInvalidImageAndMissingDescription() throws Exception {
        mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", image))
                        .param("description", "Foto"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", "not an image".getBytes()))
                        .param("description", "Foto"))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", image))
                        .param("description", "  "))
                .andExpect(status().isBadRequest());
        org.mockito.Mockito.verifyNoInteractions(storage);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "  ab  "})
    void rejectsShortDescriptionsBeforeEitherUpload(String description) throws Exception {
        mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", image))
                        .param("description", description))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A descrição deve ter no mínimo 3 caracteres."));
        mvc.perform(post("/api/photos/direct-uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"" + description + "\",\"filename\":\"foto.png\",\"size\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A descrição deve ter no mínimo 3 caracteres."));
        org.mockito.Mockito.verifyNoInteractions(storage);
        org.junit.jupiter.api.Assertions.assertEquals(0, repository.count());
    }

    @Test
    void rendersHomeAndAcceptsJpeg() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Galeria de fotos")));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB), "jpeg", output);
        String jpegUri = URI.replace(".png", ".jpeg");
        doReturn(jpegUri).when(storage).upload(any(), eq("jpg"), eq("image/jpeg"));
        doReturn(output.toByteArray()).when(storage).download(jpegUri);
        String location = mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.jpeg", "image/jpeg", output.toByteArray()))
                        .param("description", "Foto JPEG"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(location + "/content"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG));
    }

    @Test
    void storageFailureDoesNotMarkPhotoDeleted() throws Exception {
        doReturn(URI).when(storage).upload(any(), eq("png"), eq("image/png"));
        String location = mvc.perform(multipart("/api/photos")
                        .file(new MockMultipartFile("file", "foto.png", "image/png", image))
                        .param("description", "Foto"))
                .andReturn().getResponse().getHeader("Location");
        doThrow(new IllegalStateException("segredo")).when(storage).delete(URI);
        mvc.perform(delete(location)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Não foi possível acessar o armazenamento de fotos."));
        mvc.perform(get(location)).andExpect(status().isOk());
    }

    @Test
    void directUploadIsValidatedAndCanOnlyBeCompletedOnce() throws Exception {
        doReturn(new AzureStorageService.DirectUploadTarget(URI, URI + "?temporary-signature"))
                .when(storage).createUploadTarget(eq("png"), any(OffsetDateTime.class));
        doReturn(image).when(storage).downloadForValidation(URI, 10 * 1024 * 1024);
        String body = mvc.perform(post("/api/photos/direct-uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"  Sol  \",\"filename\":\"foto.png\",\"size\":100}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.uploadUrl").value(URI + "?temporary-signature"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.uploadId");
        mvc.perform(get("/api/photos")).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(post("/api/photos/direct-uploads/" + id + "/complete"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Sol"))
                .andExpect(jsonPath("$.uriBlob").value(URI));
        mvc.perform(post("/api/photos/direct-uploads/" + id + "/complete"))
                .andExpect(status().isGone());
        mvc.perform(get("/api/photos")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void invalidDirectUploadIsRemovedAndNotRegistered() throws Exception {
        doReturn(new AzureStorageService.DirectUploadTarget(URI, URI + "?temporary-signature"))
                .when(storage).createUploadTarget(eq("png"), any(OffsetDateTime.class));
        doReturn("not an image".getBytes()).when(storage).downloadForValidation(URI, 10 * 1024 * 1024);
        String body = mvc.perform(post("/api/photos/direct-uploads")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Inválida\",\"filename\":\"foto.png\",\"size\":100}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.uploadId");
        mvc.perform(post("/api/photos/direct-uploads/" + id + "/complete"))
                .andExpect(status().isBadRequest());
        verify(storage).delete(URI);
        mvc.perform(get("/api/photos")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void directUploadRejectsBadMetadataAndOversizedBlob() throws Exception {
        mvc.perform(post("/api/photos/direct-uploads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Foto\",\"filename\":\"foto.gif\",\"size\":10}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/photos/direct-uploads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Foto\",\"filename\":\"foto.png\",\"size\":10485761}"))
                .andExpect(status().isBadRequest());
        doReturn(new AzureStorageService.DirectUploadTarget(URI, URI + "?temporary-signature"))
                .when(storage).createUploadTarget(eq("png"), any(OffsetDateTime.class));
        doThrow(new InvalidPhotoException("A foto deve ter entre 1 byte e 10 MB."))
                .when(storage).downloadForValidation(URI, 10 * 1024 * 1024);
        String body = mvc.perform(post("/api/photos/direct-uploads").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Foto\",\"filename\":\"foto.png\",\"size\":100}"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.uploadId");
        mvc.perform(post("/api/photos/direct-uploads/" + id + "/complete"))
                .andExpect(status().isBadRequest());
        verify(storage).delete(URI);
        mvc.perform(get("/api/photos")).andExpect(jsonPath("$", hasSize(0)));
    }
}
