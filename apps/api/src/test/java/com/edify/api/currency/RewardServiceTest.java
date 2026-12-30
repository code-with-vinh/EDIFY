package com.edify.api.currency;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.RankingService;
import com.edify.api.ranking.SourceType;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RewardServiceTest {

    @Autowired private RewardService rewardService;
    @Autowired private CurrencyService currencyService;
    @Autowired private CurrencyTransactionRepository transactionRepository;
    @Autowired private RankingService rankingService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void rewardCreatesWalletTransactionsForEarnedRankingEventsIncludingDailyBonus() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "reward-" + System.nanoTime());

        var event = rewardService.award(
                user.getId(),
                SourceType.VOCABULARY_SESSION,
                1001L,
                RankingActivityType.COMPLETE_VOCABULARY_SESSION,
                null,
                null);

        assertThat(event).isPresent();
        // XP (ranking) stays 15 = session 10 + streak 5. Nón Lá is now decoupled:
        // session 5 + streak 3 = 8.
        assertThat(currencyService.wallet(user.getId()).balance()).isEqualTo(8);
        assertThat(transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                .extracting(CurrencyTransaction::getAmount)
                .containsExactlyInAnyOrder(5, 3);
        assertThat(rankingService.totalPoints(user.getId())).isEqualTo(15);
    }

    @Test
    void duplicateRewardDoesNotCreateAdditionalWalletTransactionsAndSpendingDoesNotReduceRanking() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "reward-dupe-" + System.nanoTime());

        rewardService.award(
                user.getId(),
                SourceType.GRAMMAR_LESSON,
                44L,
                RankingActivityType.COMPLETE_GRAMMAR_LESSON,
                null,
                null);
        rewardService.award(
                user.getId(),
                SourceType.GRAMMAR_LESSON,
                44L,
                RankingActivityType.COMPLETE_GRAMMAR_LESSON,
                null,
                null);

        int rankingBeforeSpend = rankingService.totalPoints(user.getId());
        currencyService.spend(user.getId(), 5, "AVATAR_ITEM", 7L, "Avatar purchase", "test-purchase-" + user.getId());

        // Nón Lá: grammar 8 + streak 3 = 11, minus 5 spent = 6. XP (ranking) stays 20.
        assertThat(currencyService.wallet(user.getId()).balance()).isEqualTo(6);
        assertThat(rankingBeforeSpend).isEqualTo(20);
        assertThat(rankingService.totalPoints(user.getId())).isEqualTo(rankingBeforeSpend);
        assertThat(transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                .extracting(CurrencyTransaction::getType)
                .containsExactlyInAnyOrder(CurrencyTransactionType.EARN, CurrencyTransactionType.EARN, CurrencyTransactionType.SPEND);
    }
}
