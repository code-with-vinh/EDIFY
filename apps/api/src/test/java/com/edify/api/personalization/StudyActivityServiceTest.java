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
import com.edify.api.ranking.RankingPeriodService;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StudyActivityServiceTest {

    @Autowired private StudyActivityService activityService;
    @Autowired private StudyActivityRepository activityRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private RankingPeriodService periodService;

    @Test
    void calculatesTargetProgressAndConsecutiveStudyStreak() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "activity-" + System.nanoTime());
        activityService.record(user.getId(), StudyActivityType.QUIZ_ATTEMPTED, PersonalizationContentType.QUIZ, 1L, 1);
        activityRepository.save(new StudyActivity(user, StudyActivityType.LESSON_COMPLETED, PersonalizationContentType.GRAMMAR, 2L, 1, null, periodService.today().minusDays(1)));

        var progress = activityService.targetProgress(user.getId(), null);
        assertThat(progress.get("completed")).isEqualTo(1L);
        assertThat(activityService.currentStreak(user.getId())).isEqualTo(2);
    }

    @Test
    void ignoresNonStudyActivitiesForTargetsAndStreak() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "non-study-" + System.nanoTime());
        activityService.record(
                user.getId(),
                LearningActivityType.PROGRESS_VIEWED,
                LearningModule.PROGRESS,
                null,
                null,
                "Progress",
                "Viewed progress",
                null,
                null);
        activityRepository.save(new StudyActivity(
                user,
                LearningActivityType.PREFERENCES_UPDATED,
                LearningModule.PREFERENCES,
                null,
                null,
                null,
                null,
                periodService.today()));

        var progress = activityService.targetProgress(user.getId(), null);
        assertThat(progress.get("completed")).isEqualTo(0L);
        assertThat(activityService.currentStreak(user.getId())).isZero();
    }
}
