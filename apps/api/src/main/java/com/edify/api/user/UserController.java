package com.edify.api.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

import org.springframework.transaction.annotation.Transactional;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private final UserRepository userRepository;
    private final CloudinaryAvatarUploadService avatarUploadService;

    public UserController(UserRepository userRepository, CloudinaryAvatarUploadService avatarUploadService) {
        this.userRepository = userRepository;
        this.avatarUploadService = avatarUploadService;
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    public UserProfileResponse currentUser(@AuthenticationPrincipal CurrentUser currentUser) {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        return UserProfileResponse.from(user);
    }

    @PatchMapping("/me")
    @Transactional
    public UserProfileResponse updateProfile(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestBody UpdateUserProfileRequest request) {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        String username = request.username().trim();

        userRepository.findByUsernameIgnoreCase(username)
                .filter(existing -> !existing.getId().equals(user.getId()))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Username is already in use");
                });

        user.updateUsername(username);
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }

    @PatchMapping("/me/avatar/photo")
    @Transactional
    public UserProfileResponse updateAvatarPhoto(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam("file") MultipartFile file) {
        User user = userRepository.findById(currentUser.id())
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        String avatarUrl = avatarUploadService.uploadProfileAvatar(file, user.getId().toString());
        user.updateAvatarUrl(avatarUrl);
        userRepository.save(user);
        return UserProfileResponse.from(user);
    }
}
