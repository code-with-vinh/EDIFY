package com.edify.api.personalization;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LearningActivityServiceTest {

    @Autowired private StudyActivityService activityService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void recordsCanonicalActivityAndKeepsRecentActivitiesPerUser() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "activity-user-" + System.nanoTime());
        var other = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "activity-other-" + System.nanoTime());

        activityService.record(user.getId(), LearningActivityType.VOCABULARY_VIEWED, LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY, 10L, "Word", "Viewed vocabulary: Word", null, "{\"source\":\"test\"}");
        activityService.record(other.getId(), LearningActivityType.QUIZ_SUBMITTED, LearningModule.QUIZ,
                PersonalizationContentType.QUIZ, 20L, "Quiz", "Other quiz", null, null);

        var recent = activityService.recent(user.getId());

        assertThat(recent).hasSize(1);
        assertThat(recent.getFirst().activityType()).isEqualTo(LearningActivityType.VOCABULARY_VIEWED);
        assertThat(recent.getFirst().module()).isEqualTo(LearningModule.VOCABULARY);
        assertThat(recent.getFirst().targetId()).isEqualTo(10L);
        assertThat(recent.getFirst().metadataJson()).contains("source");
    }
}
