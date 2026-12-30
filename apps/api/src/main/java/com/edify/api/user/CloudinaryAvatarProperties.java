package com.edify.api.user;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.cloudinary")
public class CloudinaryAvatarProperties {
    private boolean enabled;
    private String cloudName = "";
    private String apiKey = "";
    private String apiSecret = "";
    private String avatarFolder = "edify/profile-avatars";
    private int maxFileSizeMb = 5;
    private String allowedFormats = "png,jpg,jpeg,webp";
    private String previewTransformation = "c_fill,w_256,h_256";

    public long maxFileSizeBytes() {
        return Math.max(1, maxFileSizeMb) * 1024L * 1024L;
    }

    public boolean enabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String cloudName() { return cloudName; }
    public void setCloudName(String cloudName) { this.cloudName = cloudName; }
    public String apiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String apiSecret() { return apiSecret; }
    public void setApiSecret(String apiSecret) { this.apiSecret = apiSecret; }
    public String avatarFolder() { return avatarFolder; }
    public void setAvatarFolder(String avatarFolder) { this.avatarFolder = avatarFolder; }
    public int maxFileSizeMb() { return maxFileSizeMb; }
    public void setMaxFileSizeMb(int maxFileSizeMb) { this.maxFileSizeMb = maxFileSizeMb; }
    public String allowedFormats() { return allowedFormats; }
    public void setAllowedFormats(String allowedFormats) { this.allowedFormats = allowedFormats; }
    public String previewTransformation() { return previewTransformation; }
    public void setPreviewTransformation(String previewTransformation) { this.previewTransformation = previewTransformation; }
}
