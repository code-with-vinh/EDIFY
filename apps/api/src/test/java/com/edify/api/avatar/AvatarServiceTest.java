package com.edify.api.avatar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.currency.CurrencyService;
import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AvatarServiceTest {

    @Autowired private AvatarShopService shopService;
    @Autowired private AvatarPurchaseService purchaseService;
    @Autowired private AvatarEquipmentService equipmentService;
    @Autowired private AvatarItemRepository itemRepository;
    @Autowired private UserAvatarItemRepository ownedRepository;
    @Autowired private CurrencyService currencyService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void shopShowsActiveItemsAndPurchaseEnforcesBalanceStatusAndDuplicateOwnership() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "avatar-shop-" + System.nanoTime());
        var creator = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "avatar-staff-" + System.nanoTime());
        var active = itemRepository.save(item("Green Shirt", AvatarCategory.SHIRT, 40, AvatarItemStatus.ACTIVE, creator));
        var draft = itemRepository.save(item("Draft Hat", AvatarCategory.HAT, 1, AvatarItemStatus.DRAFT, creator));

        assertThat(shopService.activeItems(user.getId(), null, null)).extracting("id").contains(active.getId()).doesNotContain(draft.getId());
        assertThatThrownBy(() -> purchaseService.purchase(user.getId(), active.getId()))
                .isInstanceOf(com.edify.api.currency.InsufficientCurrencyException.class);

        currencyService.earn(user.getId(), 100, "TEST", 1L, "Seed balance", "seed-avatar-shop");
        var purchase = purchaseService.purchase(user.getId(), active.getId());

        assertThat(purchase.wallet().balance()).isEqualTo(60);
        assertThat(ownedRepository.existsByUserIdAndItemId(user.getId(), active.getId())).isTrue();
        assertThatThrownBy(() -> purchaseService.purchase(user.getId(), active.getId()))
                .isInstanceOf(DuplicateResourceException.class);
        assertThatThrownBy(() -> purchaseService.purchase(user.getId(), draft.getId()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void equipmentRequiresOwnershipReplacesSameCategoryAndKeepsArchivedOwnedItemsUsable() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "avatar-equip-" + System.nanoTime());
        var creator = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "avatar-creator-" + System.nanoTime());
        var firstHat = itemRepository.save(item("First Hat", AvatarCategory.HAT, 0, AvatarItemStatus.ACTIVE, creator));
        var secondHat = itemRepository.save(item("Second Hat", AvatarCategory.HAT, 0, AvatarItemStatus.ACTIVE, creator));

        assertThatThrownBy(() -> equipmentService.equip(user.getId(), firstHat.getId()))
                .isInstanceOf(IllegalArgumentException.class);

        purchaseService.purchase(user.getId(), firstHat.getId());
        purchaseService.purchase(user.getId(), secondHat.getId());
        equipmentService.equip(user.getId(), firstHat.getId());
        var equipped = equipmentService.equip(user.getId(), secondHat.getId());

        assertThat(equipped.equipment()).hasSize(1);
        assertThat(equipped.equipment().getFirst().item().id()).isEqualTo(secondHat.getId());

        secondHat.archive();
        var archivedStillEquipped = equipmentService.equip(user.getId(), secondHat.getId());
        assertThat(archivedStillEquipped.equipment().getFirst().item().status()).isEqualTo(AvatarItemStatus.ARCHIVED);

        assertThat(equipmentService.unequip(user.getId(), AvatarCategory.HAT).equipment()).isEmpty();
    }

    @Test
    void outfitSetUnequipsShirtPantsAndHatAndIndividualPiecesUnequipSet() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "avatar-set-" + System.nanoTime());
        var creator = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "avatar-set-creator-" + System.nanoTime());
        var shirt = itemRepository.save(item("Set Test Shirt", AvatarCategory.SHIRT, 0, AvatarItemStatus.ACTIVE, creator));
        var pants = itemRepository.save(item("Set Test Pants", AvatarCategory.PANTS, 0, AvatarItemStatus.ACTIVE, creator));
        var hat = itemRepository.save(item("Set Test Hat", AvatarCategory.HAT, 0, AvatarItemStatus.ACTIVE, creator));
        var outfitSet = itemRepository.save(item("Complete Set", AvatarCategory.SET, 0, AvatarItemStatus.ACTIVE, creator));

        purchaseService.purchase(user.getId(), shirt.getId());
        purchaseService.purchase(user.getId(), pants.getId());
        purchaseService.purchase(user.getId(), hat.getId());
        purchaseService.purchase(user.getId(), outfitSet.getId());
        equipmentService.equip(user.getId(), shirt.getId());
        equipmentService.equip(user.getId(), pants.getId());
        equipmentService.equip(user.getId(), hat.getId());

        var setEquipped = equipmentService.equip(user.getId(), outfitSet.getId());
        assertThat(setEquipped.equipment()).extracting("category").containsExactly(AvatarCategory.SET);

        var shirtEquipped = equipmentService.equip(user.getId(), shirt.getId());
        assertThat(shirtEquipped.equipment()).extracting("category").containsExactly(AvatarCategory.SHIRT);
    }

    private AvatarItem item(String name, AvatarCategory category, int price, AvatarItemStatus status, User creator) {
        return new AvatarItem(name, category, AvatarRarity.COMMON, price, "/avatars/" + name.toLowerCase().replace(' ', '-') + ".png", null, status, creator);
    }
}
