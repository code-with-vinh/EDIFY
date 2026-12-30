package com.edify.api.currency;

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
import com.edify.api.ranking.LearningPointEvent;
import com.edify.api.ranking.LearningPointEventRepository;
import com.edify.api.ranking.RankingActivityType;
import com.edify.api.ranking.RankingPeriodService;
import com.edify.api.ranking.RankingService;
import com.edify.api.ranking.SourceType;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CurrencyServiceTest {

    @Autowired private CurrencyService currencyService;
    @Autowired private CurrencyTransactionRepository transactionRepository;
    @Autowired private LearningPointEventRepository learningPointEventRepository;
    @Autowired private RankingPeriodService rankingPeriodService;
    @Autowired private RankingService rankingService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void walletTracksEarnSpendRefundAndAdjustWithoutInflatingEarnedTotals() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "currency-" + System.nanoTime());

        var earn = currencyService.earn(user.getId(), 30, "QUIZ", 1L, "Quiz reward", "earn-key");
        currencyService.spend(user.getId(), 10, "AVATAR_ITEM", 2L, "Purchase", "spend-key");
        currencyService.refund(user.getId(), 5, "AVATAR_ITEM", 2L, "Refund", "refund-key");
        currencyService.adjust(user.getId(), 7, "ADMIN", null, "Adjustment", "adjust-key");

        assertThat(earn).isPresent();
        var wallet = currencyService.wallet(user.getId());
        assertThat(wallet.balance()).isEqualTo(32);
        assertThat(wallet.totalEarned()).isEqualTo(30);
        assertThat(wallet.totalSpent()).isEqualTo(10);
        assertThat(transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId()))
                .extracting(CurrencyTransaction::getType)
                .contains(CurrencyTransactionType.EARN, CurrencyTransactionType.SPEND, CurrencyTransactionType.REFUND, CurrencyTransactionType.ADJUST);
    }

    @Test
    void duplicateEarnDeduplicationKeyDoesNotChangeBalance() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "currency-dupe-" + System.nanoTime());

        assertThat(currencyService.earn(user.getId(), 15, "QUIZ", 1L, "Quiz reward", "same-key")).isPresent();
        assertThat(currencyService.earn(user.getId(), 15, "QUIZ", 1L, "Quiz reward", "same-key")).isEmpty();

        assertThat(currencyService.wallet(user.getId()).balance()).isEqualTo(15);
    }

    @Test
    void spendRejectsInsufficientBalance() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "currency-low-" + System.nanoTime());

        assertThatThrownBy(() -> currencyService.spend(user.getId(), 1, "AVATAR_ITEM", 1L, "Purchase", "spend-low"))
                .isInstanceOf(InsufficientCurrencyException.class);
    }

    @Test
    void existingLearningPointEventsRemainRankingHistoryWhileWalletStartsAtZero() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "currency-legacy-" + System.nanoTime());
        var now = java.time.Instant.now();
        learningPointEventRepository.save(new LearningPointEvent(
                user,
                SourceType.QUIZ_ATTEMPT,
                700L,
                RankingActivityType.SUBMIT_QUIZ,
                25,
                null,
                rankingPeriodService.eventDate(now),
                rankingPeriodService.eventWeek(now),
                now,
                null,
                "legacy-ranking-" + user.getId()));

        assertThat(rankingService.totalPoints(user.getId())).isEqualTo(25);
        assertThat(currencyService.wallet(user.getId()).balance()).isZero();
        assertThat(currencyService.wallet(user.getId()).totalEarned()).isZero();
        assertThat(transactionRepository.findByUserIdOrderByCreatedAtDesc(user.getId())).isEmpty();
    }
}
