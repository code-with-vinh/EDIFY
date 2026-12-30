package com.edify.api.avatar;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Set;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.RoleCode;
import com.edify.api.security.JwtTokenProvider;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.user.CloudinaryAvatarUploadService;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AvatarAuthorizationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private AvatarItemRepository itemRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtTokenProvider tokenProvider;
    @MockitoBean private CloudinaryAvatarUploadService uploadService;

    @Test
    void staffCreatesDraftButCannotActivateAndAdminCanActivate() throws Exception {
        when(uploadService.uploadAvatarItem(any(), anyString()))
                .thenReturn(new CloudinaryAvatarUploadService.AvatarItemUpload(
                        "https://res.cloudinary.com/demo/image/upload/staff-shirt.png",
                        "https://res.cloudinary.com/demo/image/upload/c_fit,w_256,h_256/staff-shirt.png"));
        String staffToken = token(RoleCode.STAFF, "staff-avatar@example.com", "staffavatar");
        String adminToken = token(RoleCode.ADMIN, "admin-avatar@example.com", "adminavatar");
        var creator = userRepository.findAll().stream().findFirst().orElseThrow();
        var draft = itemRepository.save(new AvatarItem("Draft Hair", AvatarCategory.HAIR, AvatarRarity.COMMON, 10, "/avatars/hair.png", null, AvatarItemStatus.DRAFT, creator));
        var active = itemRepository.save(new AvatarItem("Active Hat", AvatarCategory.HAT, AvatarRarity.COMMON, 10, "/avatars/hat.png", null, AvatarItemStatus.ACTIVE, creator));
        var archived = itemRepository.save(new AvatarItem("Archived Pet", AvatarCategory.PET, AvatarRarity.COMMON, 10, "/avatars/pet.png", null, AvatarItemStatus.ARCHIVED, creator));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/staff/avatar-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                        .file(metadata("""
                                {
                                  "name": "Staff Shirt",
                                  "category": "SHIRT",
                                  "rarity": "COMMON",
                                  "price": 10
                                }
                                """))
                        .file(image()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.assetUrl").value("https://res.cloudinary.com/demo/image/upload/staff-shirt.png"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/staff/avatar-items")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                        .file(metadata("""
                                {
                                  "name": "",
                                  "category": "SHIRT",
                                  "rarity": "COMMON",
                                  "price": 10
                                }
                                """))
                        .file(image()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/admin/avatar-items/{id}/activate", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/avatar-items/{id}/activate", draft.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/staff/avatar-items/{id}", active.getId())
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + staffToken)
                        .file(metadata("""
                                {
                                  "name": "Edited Active Hat",
                                  "category": "HAT",
                                  "rarity": "COMMON",
                                  "price": 10
                                }
                                """)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only draft avatar items can be edited"));

        mockMvc.perform(post("/api/v1/admin/avatar-items/{id}/activate", archived.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only draft avatar items can be activated"));
    }

    private MockMultipartFile metadata(String json) {
        return new MockMultipartFile("metadata", "metadata.json", MediaType.APPLICATION_JSON_VALUE, json.getBytes());
    }

    private MockMultipartFile image() throws Exception {
        BufferedImage image = new BufferedImage(800, 800, BufferedImage.TYPE_INT_ARGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return new MockMultipartFile("file", "item.png", MediaType.IMAGE_PNG_VALUE, output.toByteArray());
    }

    private String token(RoleCode roleCode, String email, String username) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseGet(() -> roleRepository.save(new Role(roleCode, roleCode.name())));
        User user = userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
        return tokenProvider.createToken(user.getId(), user.getEmail(), Set.of(roleCode));
    }
}
