package com.edify.api.user;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CloudinaryAvatarUploadService {
    private static final int AVATAR_ITEM_ARTBOARD_SIZE = 800;

    private static final Set<String> SAFE_CONTENT_TYPES = Set.of(
            MediaType.IMAGE_PNG_VALUE,
            MediaType.IMAGE_JPEG_VALUE,
            "image/webp");

    private final CloudinaryAvatarProperties properties;
    private final RestClient restClient;

    public CloudinaryAvatarUploadService(CloudinaryAvatarProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.create();
    }

    public String uploadProfileAvatar(MultipartFile file, String userId) {
        validateProfileImage(file);

        long timestamp = Instant.now().getEpochSecond();
        String folder = emptyToDefault(properties.avatarFolder(), "edify/profile-avatars");
        Map<String, String> signedParams = new TreeMap<>();
        signedParams.put("folder", folder);
        signedParams.put("public_id", "user-" + userId);
        signedParams.put("overwrite", "true");
        signedParams.put("timestamp", Long.toString(timestamp));

        return upload(file, signedParams).secure_url();
    }

    public AvatarItemUpload uploadAvatarItem(MultipartFile file, String category) {
        validateAvatarItem(file);
        if (!properties.enabled()) {
            String dataUrl = localDataUrl(file);
            return new AvatarItemUpload(dataUrl, dataUrl);
        }

        long timestamp = Instant.now().getEpochSecond();
        String folder = emptyToDefault(properties.avatarFolder(), "edify/avatar-assets")
                + "/" + category.toLowerCase(Locale.ROOT);
        Map<String, String> signedParams = new TreeMap<>();
        signedParams.put("folder", folder);
        signedParams.put("public_id", UUID.randomUUID().toString());
        signedParams.put("timestamp", Long.toString(timestamp));

        CloudinaryUploadResponse response = upload(file, signedParams);
        return new AvatarItemUpload(response.secure_url(), previewUrl(response.secure_url()));
    }

    private CloudinaryUploadResponse upload(MultipartFile file, Map<String, String> signedParams) {
        validateCloudinaryConfiguration();
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", fileResource(file));
        body.add("api_key", required(properties.apiKey(), "Cloudinary API key is not configured"));
        signedParams.forEach(body::add);
        body.add("signature", sign(signedParams));

        CloudinaryUploadResponse response = restClient.post()
                .uri(uploadUrl())
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(CloudinaryUploadResponse.class);

        if (response == null || response.secure_url() == null || response.secure_url().isBlank()) {
            throw new IllegalStateException("Cloudinary did not return an uploaded avatar URL");
        }
        return response;
    }

    private void validateProfileImage(MultipartFile file) {
        validateCloudinaryConfiguration();
        validateFileAndSize(file);
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!SAFE_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("Avatar image must be PNG, JPG, or WEBP");
        }

        String extension = extension(file.getOriginalFilename());
        if (!allowedFormats().contains(extension)) {
            throw new IllegalArgumentException("Avatar image format is not allowed");
        }
    }

    private void validateAvatarItem(MultipartFile file) {
        validateFileAndSize(file);
        if (!MediaType.IMAGE_PNG_VALUE.equalsIgnoreCase(file.getContentType())
                || !"png".equals(extension(file.getOriginalFilename()))) {
            throw new IllegalArgumentException("Avatar item image must be a PNG file");
        }
        try {
            BufferedImage image = ImageIO.read(file.getInputStream());
            if (image == null) {
                throw new IllegalArgumentException("Avatar item image is not a valid PNG file");
            }
            if (image.getWidth() != AVATAR_ITEM_ARTBOARD_SIZE || image.getHeight() != AVATAR_ITEM_ARTBOARD_SIZE) {
                throw new IllegalArgumentException("Avatar item image must be exactly 800x800 pixels");
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read avatar item image", exception);
        }
    }

    private void validateFileAndSize(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Avatar image is required");
        }
        if (file.getSize() > properties.maxFileSizeBytes()) {
            throw new IllegalArgumentException("Avatar image is too large");
        }

    }

    private void validateCloudinaryConfiguration() {
        if (!properties.enabled()) {
            throw new IllegalStateException("Cloudinary avatar upload is not enabled");
        }
        required(properties.cloudName(), "Cloudinary cloud name is not configured");
        required(properties.apiSecret(), "Cloudinary API secret is not configured");
    }

    private String localDataUrl(MultipartFile file) {
        try {
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(file.getBytes());
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read avatar image", exception);
        }
    }

    private String previewUrl(String assetUrl) {
        String transformation = emptyToDefault(properties.previewTransformation(), "c_fit,w_256,h_256");
        return assetUrl.replace("/upload/", "/upload/" + transformation + "/");
    }

    private Set<String> allowedFormats() {
        String configured = emptyToDefault(properties.allowedFormats(), "png,jpg,jpeg,webp");
        return Arrays.stream(configured.split(","))
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .filter(value -> !value.isBlank())
                .collect(Collectors.toUnmodifiableSet());
    }

    private ByteArrayResource fileResource(MultipartFile file) {
        try {
            return new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename() == null ? "avatar.png" : file.getOriginalFilename();
                }
            };
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read avatar image", exception);
        }
    }

    private String uploadUrl() {
        return "https://api.cloudinary.com/v1_1/" + required(properties.cloudName(), "Cloudinary cloud name is not configured") + "/image/upload";
    }

    private String sign(Map<String, String> params) {
        String payload = params.entrySet().stream()
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"))
                + required(properties.apiSecret(), "Cloudinary API secret is not configured");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-1 signing is unavailable", exception);
        }
    }

    private static String required(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(message);
        }
        return value;
    }

    private static String emptyToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String extension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private record CloudinaryUploadResponse(String secure_url) {
    }

    public record AvatarItemUpload(String assetUrl, String previewUrl) {
    }
}
