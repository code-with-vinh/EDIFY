package com.edify.api.vocabulary;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.PublishStatus;
import com.edify.api.common.RoleCode;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VocabularyReviewStateServiceTest {

    @Autowired private VocabularyReviewStateService reviewStateService;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void flashcardResponsesAffectMasteryAndReviewStatus() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "review-state-" + System.nanoTime());
        var item = vocabularyRepository.save(new VocabularyItem("Lesson", "Master", "meaning", "/m/", "example", "vi", "A2", "Business", PublishStatus.PUBLISHED));

        var easy = reviewStateService.record(user.getId(), item, FlashcardResponse.EASY);
        var hard = reviewStateService.record(user.getId(), item, FlashcardResponse.HARD);

        assertThat(easy.getEasyCount()).isEqualTo(1);
        assertThat(easy.getMasteryScore()).isPositive();
        assertThat(hard.getHardCount()).isEqualTo(1);
        assertThat(hard.getStatus()).isEqualTo(VocabularyReviewStatus.HARD);
        assertThat(hard.getNextReviewAt()).isNotNull();
    }
}
