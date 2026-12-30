package com.edify.api.personalization;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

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
import com.edify.api.vocabulary.VocabularyItem;
import com.edify.api.vocabulary.VocabularyItemRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class VocabularyReviewServiceTest {

    @Autowired private VocabularyReviewService reviewService;
    @Autowired private VocabularyReviewItemRepository reviewRepository;
    @Autowired private VocabularyItemRepository vocabularyRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void schedulesLearnedVocabularyOnceAndReschedulesByResult() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "review-" + System.nanoTime());
        var item = vocabularyRepository.save(new VocabularyItem("Lesson", "review-word", "meaning", "/r/", "example", "vi", "A2", "Topic", PublishStatus.PUBLISHED));

        reviewService.scheduleLearned(user, item);
        reviewService.scheduleLearned(user, item);
        assertThat(reviewRepository.findAll()).hasSize(1);

        var dueItem = reviewRepository.save(new VocabularyReviewItem(user, item, LocalDate.now()));
        var response = reviewService.record(user.getId(), dueItem.getId(), ReviewResult.REMEMBERED);
        assertThat(response.reviewCount()).isEqualTo(1);
        assertThat(response.nextReviewIntervalDays()).isGreaterThanOrEqualTo(3);
    }
}
