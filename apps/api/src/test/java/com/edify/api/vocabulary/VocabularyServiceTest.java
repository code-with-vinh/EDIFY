package com.edify.api.vocabulary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.exception.PremiumRequiredException;
import com.edify.api.personalization.Bookmark;
import com.edify.api.personalization.BookmarkRepository;
import com.edify.api.personalization.PersonalizationContentType;
import com.edify.api.user.Role;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VocabularyServiceTest {

    @Autowired
    private VocabularyService vocabularyService;

    @Autowired
    private VocabularyItemRepository vocabularyItemRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private BookmarkRepository bookmarkRepository;

    @Test
    void listReturnsPublishedItemsWithLearnedState() {
        User user = createStudent("vocab-service@example.com", "vocabservice");
        VocabularyItem published = vocabularyItemRepository.save(item("Invoice", "Business", PublishStatus.PUBLISHED));
        vocabularyItemRepository.save(item("Draft word", "Business", PublishStatus.DRAFT));

        var beforeLearning = vocabularyService.list(user.getId(), null, "business", null);
        vocabularyService.markLearned(user.getId(), published.getId());
        var learned = vocabularyService.list(user.getId(), null, null, true);
        var unlearned = vocabularyService.list(user.getId(), null, null, false);

        assertThat(beforeLearning).hasSize(1);
        assertThat(beforeLearning.getFirst().learned()).isFalse();
        assertThat(learned).hasSize(1);
        assertThat(learned.getFirst().id()).isEqualTo(published.getId());
        assertThat(unlearned).isEmpty();
    }

    @Test
    void listRedactsPremiumVocabularyDetailsForFreeLearner() {
        User user = createStudent("vocab-premium-service@example.com", "vocabpremiumservice");
        VocabularyItem premium = item("Exclusive", "Business", PublishStatus.PUBLISHED);
        premium.updateAccessLabel(AccessLabel.PREMIUM);
        vocabularyItemRepository.save(premium);

        var response = vocabularyService.list(user.getId(), null, null, null);
        var premiumResponse = response.stream()
                .filter(item -> item.id().equals(premium.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(premiumResponse.word()).isEqualTo("Exclusive");
        assertThat(premiumResponse.level()).isEqualTo("B1");
        assertThat(premiumResponse.topic()).isEqualTo("Business");
        assertThat(premiumResponse.meaning()).isNull();
        assertThat(premiumResponse.exampleSentence()).isNull();
        assertThat(premiumResponse.exampleSentenceMeaning()).isNull();
    }

    @Test
    void listFiltersByAccessTypeAndIncludesBookmarkAndAccessState() {
        User user = createStudent("vocab-state@example.com", "vocabstate");
        VocabularyItem free = vocabularyItemRepository.save(item("Open", "Business", PublishStatus.PUBLISHED));
        VocabularyItem premium = item("Exclusive", "Business", PublishStatus.PUBLISHED);
        premium.updateAccessLabel(AccessLabel.PREMIUM);
        premium = vocabularyItemRepository.save(premium);
        bookmarkRepository.save(new Bookmark(user, PersonalizationContentType.VOCABULARY, free.getId()));

        var freeOnly = vocabularyService.list(user.getId(), null, null, null, AccessLabel.FREE);
        var premiumOnly = vocabularyService.list(user.getId(), null, null, null, AccessLabel.PREMIUM);

        assertThat(freeOnly).extracting("id").containsExactly(free.getId());
        assertThat(freeOnly.getFirst().isBookmarked()).isTrue();
        assertThat(freeOnly.getFirst().isAccessible()).isTrue();
        assertThat(freeOnly.getFirst().accessType()).isEqualTo(AccessLabel.FREE);
        assertThat(premiumOnly).extracting("id").containsExactly(premium.getId());
        assertThat(premiumOnly.getFirst().isAccessible()).isFalse();
        assertThat(premiumOnly.getFirst().meaning()).isNull();
    }

    @Test
    void detailBlocksPremiumVocabularyForFreeLearner() {
        User user = createStudent("vocab-detail@example.com", "vocabdetail");
        VocabularyItem premium = item("Locked", "Business", PublishStatus.PUBLISHED);
        premium.updateAccessLabel(AccessLabel.PREMIUM);
        premium = vocabularyItemRepository.save(premium);

        Long premiumId = premium.getId();
        assertThatThrownBy(() -> vocabularyService.getDetail(user.getId(), premiumId))
                .isInstanceOf(PremiumRequiredException.class);
    }

    private User createStudent(String email, String username) {
        Role role = roleRepository.findByCode(RoleCode.STUDENT)
                .orElseGet(() -> roleRepository.save(new Role(RoleCode.STUDENT, "Student")));
        return userRepository.save(new User(email, username, passwordEncoder.encode("password123"), role));
    }

    private VocabularyItem item(String word, String topic, PublishStatus publishStatus) {
        return new VocabularyItem(
                "Workplace words",
                word,
                "meaning",
                "/word/",
                "Example sentence.",
                "Example meaning.",
                "B1",
                topic,
                publishStatus);
    }
}
