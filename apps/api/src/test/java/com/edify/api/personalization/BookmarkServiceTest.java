package com.edify.api.personalization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
import com.edify.api.exception.DuplicateResourceException;
import com.edify.api.exception.PremiumBookmarkRequiredException;
import com.edify.api.payment.domain.PaymentOrder;
import com.edify.api.payment.infrastructure.PaymentOrderRepository;
import com.edify.api.personalization.dto.BookmarkInput;
import com.edify.api.subscription.application.SubscriptionService;
import com.edify.api.subscription.infrastructure.SubscriptionPlanRepository;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookmarkServiceTest {

    @Autowired private BookmarkService bookmarkService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private BookmarkRepository bookmarkRepository;
    @Autowired private SubscriptionService subscriptionService;
    @Autowired private SubscriptionPlanRepository planRepository;
    @Autowired private PaymentOrderRepository orderRepository;

    @Test
    void preventsDuplicateBookmarksAndBlocksPremiumContentForFreeLearner() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "bookmark-" + System.nanoTime());
        var freeItem = vocabularyRepository.save(vocabulary("free-word"));
        var premiumItem = vocabulary("premium-word");
        premiumItem.updateAccessLabel(AccessLabel.PREMIUM);
        premiumItem = vocabularyRepository.save(premiumItem);

        var created = bookmarkService.create(user.getId(), new BookmarkInput(PersonalizationContentType.VOCABULARY, freeItem.getId()));
        assertThat(created.title()).isEqualTo("free-word");

        Long freeId = freeItem.getId();
        assertThatThrownBy(() -> bookmarkService.create(user.getId(), new BookmarkInput(PersonalizationContentType.VOCABULARY, freeId)))
                .isInstanceOf(DuplicateResourceException.class);

        Long premiumId = premiumItem.getId();
        assertThatThrownBy(() -> bookmarkService.create(user.getId(), new BookmarkInput(PersonalizationContentType.VOCABULARY, premiumId)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Premium");
    }

    @Test
    void toggleVocabularyBookmarkAddsAndRemovesPerUserOnly() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "bookmark-toggle-" + System.nanoTime());
        var other = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "bookmark-toggle-other-" + System.nanoTime());
        var item = vocabularyRepository.save(vocabulary("toggle-word"));

        var added = bookmarkService.toggleVocabulary(user.getId(), item.getId());
        var otherAdded = bookmarkService.toggleVocabulary(other.getId(), item.getId());
        var removed = bookmarkService.toggleVocabulary(user.getId(), item.getId());

        assertThat(added.bookmarked()).isTrue();
        assertThat(otherAdded.bookmarked()).isTrue();
        assertThat(removed.bookmarked()).isFalse();
        assertThat(bookmarkRepository.existsByUserIdAndContentTypeAndContentId(user.getId(), PersonalizationContentType.VOCABULARY, item.getId())).isFalse();
        assertThat(bookmarkRepository.existsByUserIdAndContentTypeAndContentId(other.getId(), PersonalizationContentType.VOCABULARY, item.getId())).isTrue();
    }

    @Test
    void toggleVocabularyBookmarkRejectsPremiumItemForFreeLearnerWithExactMessageAndNoSavedState() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "bookmark-premium-" + System.nanoTime());
        var premiumItem = vocabulary("premium-toggle-word");
        premiumItem.updateAccessLabel(AccessLabel.PREMIUM);
        premiumItem = vocabularyRepository.save(premiumItem);
        Long premiumId = premiumItem.getId();

        assertThatThrownBy(() -> bookmarkService.toggleVocabulary(user.getId(), premiumId))
                .isInstanceOf(PremiumBookmarkRequiredException.class)
                .hasMessage("This is a Premium vocabulary item. Upgrade to Premium to bookmark and review it later.");

        assertThat(bookmarkRepository.existsByUserIdAndContentTypeAndContentId(user.getId(), PersonalizationContentType.VOCABULARY, premiumId)).isFalse();
    }

    @Test
    void toggleVocabularyBookmarkAllowsPremiumLearnerToBookmarkPremiumItem() {
        User user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "bookmark-premium-ok-" + System.nanoTime());
        var plan = TestFixtures.plan(planRepository, "PREMIUM_BOOKMARK_" + System.nanoTime(), 30, "100000");
        var order = orderRepository.save(new PaymentOrder("ORDER-PREMIUM-BOOKMARK-" + System.nanoTime(), user, plan));
        subscriptionService.activateFromVerifiedPayment(user.getId(), plan, order, java.time.Instant.now());
        var premiumItem = vocabulary("premium-allowed-word");
        premiumItem.updateAccessLabel(AccessLabel.PREMIUM);
        premiumItem = vocabularyRepository.save(premiumItem);

        var toggled = bookmarkService.toggleVocabulary(user.getId(), premiumItem.getId());

        assertThat(toggled.bookmarked()).isTrue();
        assertThat(bookmarkRepository.existsByUserIdAndContentTypeAndContentId(user.getId(), PersonalizationContentType.VOCABULARY, premiumItem.getId())).isTrue();
    }

    private VocabularyItem vocabulary(String word) {
        return new VocabularyItem("Lesson", word, "meaning", "/w/", "example", "vi", "A2", "Topic", PublishStatus.PUBLISHED);
    }
}
