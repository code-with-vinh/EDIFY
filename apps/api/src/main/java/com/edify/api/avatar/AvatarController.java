package com.edify.api.avatar;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.avatar.dto.AvatarCustomizationResponse;
import com.edify.api.avatar.dto.AvatarItemResponse;
import com.edify.api.avatar.dto.AvatarPurchaseResponse;
import com.edify.api.security.CurrentUser;

@RestController
@RequestMapping("/api/v1")
public class AvatarController {

    private final AvatarShopService shopService;
    private final AvatarPurchaseService purchaseService;
    private final AvatarEquipmentService equipmentService;

    public AvatarController(
            AvatarShopService shopService,
            AvatarPurchaseService purchaseService,
            AvatarEquipmentService equipmentService) {
        this.shopService = shopService;
        this.purchaseService = purchaseService;
        this.equipmentService = equipmentService;
    }

    @GetMapping("/me/avatar")
    public AvatarCustomizationResponse avatar(@AuthenticationPrincipal CurrentUser currentUser) {
        return equipmentService.avatar(currentUser.id());
    }

    @GetMapping("/avatar/items")
    public List<AvatarItemResponse> shopItems(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestParam(required = false) AvatarCategory category,
            @RequestParam(required = false) AvatarCollection collection) {
        return shopService.activeItems(currentUser.id(), category, collection);
    }

    @PostMapping("/me/avatar/items/{itemId}/purchase")
    public AvatarPurchaseResponse purchase(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long itemId) {
        return purchaseService.purchase(currentUser.id(), itemId);
    }

    @PostMapping("/me/avatar/items/{itemId}/equip")
    public AvatarCustomizationResponse equip(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable Long itemId) {
        return equipmentService.equip(currentUser.id(), itemId);
    }

    @DeleteMapping("/me/avatar/equipment/{category}")
    public AvatarCustomizationResponse unequip(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable AvatarCategory category) {
        return equipmentService.unequip(currentUser.id(), category);
    }
}
