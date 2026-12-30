package com.edify.api.avatar;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.avatar.dto.AvatarItemResponse;

@RestController
@RequestMapping("/api/v1/admin/avatar-items")
public class AdminAvatarItemController {

    private final AvatarItemManagementService service;

    public AdminAvatarItemController(AvatarItemManagementService service) {
        this.service = service;
    }

    @PostMapping("/{id}/activate")
    public AvatarItemResponse activate(@PathVariable Long id) {
        return service.activate(id);
    }

    @PostMapping("/{id}/archive")
    public AvatarItemResponse archive(@PathVariable Long id) {
        return service.archive(id);
    }
}
