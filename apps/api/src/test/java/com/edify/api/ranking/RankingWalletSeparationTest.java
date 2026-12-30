package com.edify.api.ranking;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.avatar.AvatarCategory;
import com.edify.api.avatar.AvatarEquipmentService;
import com.edify.api.avatar.AvatarItem;
import com.edify.api.avatar.AvatarItemRepository;
import com.edify.api.avatar.AvatarItemStatus;
import com.edify.api.avatar.AvatarPurchaseService;
import com.edify.api.avatar.AvatarRarity;
import com.edify.api.common.RoleCode;
import com.edify.api.currency.CurrencyService;
import com.edify.api.currency.RewardService;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RankingWalletSeparationTest {

    @Autowired private RewardService rewardService;
    @Autowired private CurrencyService currencyService;
    @Autowired private RankingService rankingService;
    @Autowired private RankingSummaryService rankingSummaryService;
    @Autowired private AvatarPurchaseService avatarPurchaseService;
    @Autowired private AvatarEquipmentService avatarEquipmentService;
    @Autowired private AvatarItemRepository avatarItemRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void spendingNonLaDoesNotReduceEarnedRankingScore() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "rank-wallet-" + System.nanoTime());

        rewardService.award(
                user.getId(),
                SourceType.VOCABULARY_SESSION,
                501L,
                RankingActivityType.COMPLETE_VOCABULARY_SESSION,
                null,
                null);

        int beforeSpend = rankingService.totalPoints(user.getId());
        currencyService.spend(user.getId(), 5, "AVATAR_ITEM", 10L, "Avatar purchase", "rank-wallet-spend-" + user.getId());

        assertThat(beforeSpend).isEqualTo(15);
        assertThat(rankingService.totalPoints(user.getId())).isEqualTo(beforeSpend);
        assertThat(rankingSummaryService.summary(user.getId()).totalEarnedNonLa()).isEqualTo(beforeSpend);
        // Nón Lá is decoupled from XP: session 5 + streak 3 = 8, minus 5 spent = 3.
        assertThat(currencyService.wallet(user.getId()).balance()).isEqualTo(3);
    }

    @Test
    void leaderboardEntriesExposeEquippedAvatarLayersForPreviewPopup() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "rank-avatar-" + System.nanoTime());
        var creator = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STAFF, "rank-avatar-staff-" + System.nanoTime());
        var hat = avatarItemRepository.save(item("Ranking Hat", AvatarCategory.HAT, creator));
        avatarPurchaseService.purchase(user.getId(), hat.getId());
        avatarEquipmentService.equip(user.getId(), hat.getId());

        rewardService.award(
                user.getId(),
                SourceType.VOCABULARY_SESSION,
                701L,
                RankingActivityType.COMPLETE_VOCABULARY_SESSION,
                null,
                null);

        var response = rankingService.global(user.getId(), RankingPeriod.DAILY, null, 10);

        assertThat(response.entries())
                .filteredOn(entry -> entry.userId().equals(user.getId()))
                .singleElement()
                .satisfies(entry -> assertThat(entry.avatarEquipment())
                        .singleElement()
                        .satisfies(equipment -> {
                            assertThat(equipment.category()).isEqualTo(AvatarCategory.HAT);
                            assertThat(equipment.item().name()).isEqualTo("Ranking Hat");
                        }));
    }

    private AvatarItem item(String name, AvatarCategory category, User creator) {
        return new AvatarItem(
                name,
                category,
                AvatarRarity.COMMON,
                0,
                "/avatars/" + name.toLowerCase().replace(' ', '-') + ".png",
                null,
                AvatarItemStatus.ACTIVE,
                creator);
    }
}
