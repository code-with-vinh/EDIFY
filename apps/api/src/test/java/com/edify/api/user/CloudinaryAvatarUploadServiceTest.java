package com.edify.api.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

class CloudinaryAvatarUploadServiceTest {

    private CloudinaryAvatarUploadService service;

    @BeforeEach
    void setUp() {
        CloudinaryAvatarProperties properties = new CloudinaryAvatarProperties();
        properties.setEnabled(true);
        properties.setCloudName("demo");
        properties.setApiKey("key");
        properties.setApiSecret("secret");
        service = new CloudinaryAvatarUploadService(properties);
    }

    @Test
    void rejectsAvatarItemThatIsNotPng() {
        var file = new MockMultipartFile("file", "item.jpg", MediaType.IMAGE_JPEG_VALUE, new byte[] {1, 2, 3});

        assertThatThrownBy(() -> service.uploadAvatarItem(file, "SHIRT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Avatar item image must be a PNG file");
    }

    @Test
    void rejectsAvatarItemWithWrongDimensions() throws Exception {
        var file = png(256, 800);

        assertThatThrownBy(() -> service.uploadAvatarItem(file, "SHIRT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Avatar item image must be exactly 800x800 pixels");
    }

    @Test
    void storesAvatarItemAsDataUrlWhenCloudinaryIsDisabledLocally() throws Exception {
        CloudinaryAvatarProperties properties = new CloudinaryAvatarProperties();
        properties.setEnabled(false);
        CloudinaryAvatarUploadService localService = new CloudinaryAvatarUploadService(properties);

        var upload = localService.uploadAvatarItem(png(800, 800), "BACKGROUND");

        assertThat(upload.assetUrl()).startsWith("data:image/png;base64,");
        assertThat(upload.previewUrl()).isEqualTo(upload.assetUrl());
    }

    private MockMultipartFile png(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return new MockMultipartFile("file", "item.png", MediaType.IMAGE_PNG_VALUE, output.toByteArray());
    }
}
