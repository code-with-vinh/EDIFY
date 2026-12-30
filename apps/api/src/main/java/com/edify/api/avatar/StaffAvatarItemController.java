package com.edify.api.avatar;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.edify.api.avatar.dto.AvatarItemInput;
import com.edify.api.avatar.dto.AvatarItemResponse;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/staff/avatar-items")
public class StaffAvatarItemController {

    private final AvatarItemManagementService service;

    public StaffAvatarItemController(AvatarItemManagementService service) {
        this.service = service;
    }

    @GetMapping
    public List<AvatarItemResponse> list() {
        return service.list();
    }

    @PostMapping(consumes = "multipart/form-data")
    public AvatarItemResponse create(
            @AuthenticationPrincipal CurrentUser currentUser,
            @Valid @RequestPart("metadata") AvatarItemInput input,
            @RequestPart("file") MultipartFile file) {
        return service.create(currentUser.id(), input, file);
    }

    @PutMapping(path = "/{id}", consumes = "multipart/form-data")
    public AvatarItemResponse update(
            @PathVariable Long id,
            @Valid @RequestPart("metadata") AvatarItemInput input,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        return service.update(id, input, file);
    }
}
