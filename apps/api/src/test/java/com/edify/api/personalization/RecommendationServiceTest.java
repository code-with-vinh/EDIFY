package com.edify.api.personalization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.grammar.GrammarLesson;
import com.edify.api.grammar.GrammarLessonRepository;
import com.edify.api.listening.ListeningLesson;
import com.edify.api.listening.ListeningLessonRepository;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.personalization.dto.LearnerPreferenceInput;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RecommendationServiceTest {

    @Autowired private RecommendationService recommendationService;
    @Autowired private LearnerPreferenceService preferenceService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private GrammarLessonRepository grammarRepository;
    @Autowired private ListeningLessonRepository listeningRepository;
    @Autowired private SubscriptionService subscriptionService;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private PaymentOrderRepository orderRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void filtersPremiumRecommendationsForFreeLearnersAndAddsWeakSkillForPremium() {
        var freeLearner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "rec-free-" + System.nanoTime());
        var premiumLearner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "rec-premium-" + System.nanoTime());
        vocabularyRepository.save(vocabulary("free-rec", AccessLabel.FREE));
        vocabularyRepository.save(vocabulary("premium-rec", AccessLabel.PREMIUM));

        var freeResponse = recommendationService.recommendations(freeLearner.getId());
        assertThat(freeResponse.premiumActive()).isFalse();
        assertThat(freeResponse.weakestSkill()).isEqualTo("LISTENING");
        assertThat(freeResponse.items()).allMatch(item -> item.accessLabel() == AccessLabel.FREE);

        var plan = TestFixtures.plan(planRepository, "REC_PLAN_" + System.nanoTime(), 30, "129000");
        var order = orderRepository.save(new PaymentOrder("ORDER-REC-" + System.nanoTime(), premiumLearner, plan));
        subscriptionService.activateFromVerifiedPayment(premiumLearner.getId(), plan, order, Instant.now());

        var premiumResponse = recommendationService.recommendations(premiumLearner.getId());
        assertThat(premiumResponse.premiumActive()).isTrue();
        assertThat(premiumResponse.weakestSkill()).isEqualTo("LISTENING");
        assertThat(premiumResponse.items()).anyMatch(item -> item.accessLabel() == AccessLabel.PREMIUM);
    }

    @Test
    void recommendationsIncludeItemsForMultipleFocusAreas() {
        var learner = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "rec-focus-" + System.nanoTime());
        grammarRepository.save(new GrammarLesson("Present simple", "A2", "Tenses", List.of("Use present simple."), List.of("She works."), PublishStatus.PUBLISHED));
        listeningRepository.save(new ListeningLesson("Daily directions", "A2", "Communication", "/audio/directions.mp3", "Turn left.", PublishStatus.PUBLISHED));
        vocabularyRepository.save(vocabulary("focus-word", AccessLabel.FREE));
        preferenceService.save(learner.getId(), new LearnerPreferenceInput(
                LearnerLevel.A2,
                null,
                List.of(LearningGoal.LISTENING_IMPROVEMENT, LearningGoal.GRAMMAR_IMPROVEMENT),
                DailyTargetType.MINUTES,
                15,
                null));

        var response = recommendationService.recommendations(learner.getId());

        @SuppressWarnings("unchecked")
        List<String> focusAreas = (List<String>) response.basicPlan().get("focusAreas");
        assertThat(focusAreas).containsExactly("GRAMMAR_IMPROVEMENT", "LISTENING_IMPROVEMENT");
        assertThat(response.items())
                .anyMatch(item -> item.contentType() == PersonalizationContentType.GRAMMAR)
                .anyMatch(item -> item.contentType() == PersonalizationContentType.LISTENING);
    }

    private VocabularyItem vocabulary(String word, AccessLabel accessLabel) {
        var item = new VocabularyItem("Lesson", word, "meaning", "/r/", "example", "vi", "A2", "Topic", PublishStatus.PUBLISHED);
        item.updateAccessLabel(accessLabel);
        return item;
    }
}
