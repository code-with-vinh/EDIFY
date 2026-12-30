package com.edify.api.personalization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.TestFixtures;
import com.edify.api.common.RoleCode;
import com.edify.api.personalization.dto.LearnerPreferenceInput;
import com.edify.api.user.RoleRepository;
import com.edify.api.user.UserRepository;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LearnerPreferenceServiceTest {

    @Autowired private LearnerPreferenceService preferenceService;
    @Autowired private LearnerPreferenceRepository preferenceRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void saveRequiresAtLeastOneFocusAreaAndPreservesMissingTimezone() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "pref-" + System.nanoTime());

        assertThatThrownBy(() -> preferenceService.save(user.getId(), new LearnerPreferenceInput(
                LearnerLevel.A2,
                null,
                List.of(),
                DailyTargetType.MINUTES,
                15,
                null)))
                .isInstanceOf(IllegalArgumentException.class);

        var saved = preferenceService.save(user.getId(), new LearnerPreferenceInput(
                LearnerLevel.B1,
                null,
                List.of(LearningGoal.SPEAKING_SHADOWING, LearningGoal.VOCABULARY_IMPROVEMENT),
                DailyTargetType.WORDS,
                10,
                null));

        assertThat(saved.focusAreas()).containsExactly(LearningGoal.VOCABULARY_IMPROVEMENT, LearningGoal.SPEAKING_SHADOWING);
        assertThat(saved.timezone()).isNull();
    }

    @Test
    void malformedLegacyFocusAreasFallBackToValidValuesOrSingleGoal() {
        var user = TestFixtures.user(userRepository, roleRepository, passwordEncoder, RoleCode.STUDENT, "pref-legacy-" + System.nanoTime());
        preferenceService.save(user.getId(), new LearnerPreferenceInput(
                LearnerLevel.A2,
                LearningGoal.COMMUNICATION,
                List.of(LearningGoal.COMMUNICATION),
                DailyTargetType.MINUTES,
                15,
                "Asia/Saigon"));
        LearnerPreference preference = preferenceRepository.findByUserId(user.getId()).orElseThrow();

        ReflectionTestUtils.setField(preference, "focusAreas", "BAD_VALUE,READING_IMPROVEMENT");
        assertThat(preferenceService.get(user.getId()).focusAreas()).containsExactly(LearningGoal.READING_IMPROVEMENT);

        ReflectionTestUtils.setField(preference, "focusAreas", "BAD_VALUE");
        assertThat(preferenceService.get(user.getId()).focusAreas()).containsExactly(LearningGoal.COMMUNICATION);
    }
}
