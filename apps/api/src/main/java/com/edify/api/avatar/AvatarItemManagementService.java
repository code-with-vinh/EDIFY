package com.edify.api.avatar;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.edify.api.avatar.dto.AvatarItemInput;
import com.edify.api.avatar.dto.AvatarItemResponse;
import com.edify.api.user.User;
import com.edify.api.user.CloudinaryAvatarUploadService;
import com.edify.api.user.UserRepository;

@Service
public class AvatarItemManagementService {

    private final AvatarItemRepository itemRepository;
    private final UserRepository userRepository;
    private final AvatarMapper mapper;
    private final CloudinaryAvatarUploadService uploadService;

    public AvatarItemManagementService(
            AvatarItemRepository itemRepository,
            UserRepository userRepository,
            AvatarMapper mapper,
            CloudinaryAvatarUploadService uploadService) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.uploadService = uploadService;
    }

    @Transactional(readOnly = true)
    public List<AvatarItemResponse> list() {
        return itemRepository.findByStatusInOrderByIdAsc(List.of(
                        AvatarItemStatus.DRAFT,
                        AvatarItemStatus.ACTIVE,
                        AvatarItemStatus.ARCHIVED))
                .stream()
                .map(mapper::toItemResponse)
                .toList();
    }

    @Transactional
    public AvatarItemResponse create(UUID creatorId, AvatarItemInput input, MultipartFile file) {
        User creator = userRepository.findById(creatorId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        var uploaded = uploadService.uploadAvatarItem(file, input.category().name());
        AvatarItem item = new AvatarItem(
                input.name(),
                input.category(),
                input.rarity(),
                input.price(),
                input.collection(),
                uploaded.assetUrl(),
                uploaded.previewUrl(),
                AvatarItemStatus.DRAFT,
                creator);
        return mapper.toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public AvatarItemResponse update(Long itemId, AvatarItemInput input, MultipartFile file) {
        AvatarItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Avatar item was not found"));
        if (item.getStatus() != AvatarItemStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft avatar items can be edited");
        }
        String assetUrl = item.getAssetUrl();
        String previewUrl = item.getPreviewUrl();
        if (file != null && !file.isEmpty()) {
            var uploaded = uploadService.uploadAvatarItem(file, input.category().name());
            assetUrl = uploaded.assetUrl();
            previewUrl = uploaded.previewUrl();
        }
        item.update(input.name(), input.category(), input.rarity(), input.price(), input.collection(), assetUrl, previewUrl);
        return mapper.toItemResponse(item);
    }

    @Transactional
    public AvatarItemResponse activate(Long itemId) {
        AvatarItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Avatar item was not found"));
        item.activate();
        return mapper.toItemResponse(item);
    }

    @Transactional
    public AvatarItemResponse archive(Long itemId) {
        AvatarItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("Avatar item was not found"));
        item.archive();
        return mapper.toItemResponse(item);
    }
}
