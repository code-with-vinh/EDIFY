package com.edify.api.personalization;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.personalization.dto.LearnerPreferenceInput;
import com.edify.api.personalization.dto.LearnerPreferenceResponse;
import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class LearnerPreferenceService {

    private final LearnerPreferenceRepository preferenceRepository;
    private final UserRepository userRepository;

    public LearnerPreferenceService(
            LearnerPreferenceRepository preferenceRepository,
            UserRepository userRepository) {
        this.preferenceRepository = preferenceRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public LearnerPreferenceResponse get(UUID userId) {
        return preferenceRepository.findByUserId(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Learner preferences were not found"));
    }

    @Transactional
    public LearnerPreferenceResponse save(UUID userId, LearnerPreferenceInput input) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        LearnerPreference preference = preferenceRepository.findByUserId(userId)
                .orElseGet(() -> new LearnerPreference(user));
        preference.update(input.level(), normalizeFocusAreas(input), input.dailyTargetType(), input.dailyTargetValue(), input.timezone());
        return toResponse(preferenceRepository.save(preference));
    }

    private LearnerPreferenceResponse toResponse(LearnerPreference preference) {
        return new LearnerPreferenceResponse(
                preference.getId(),
                preference.getLevel(),
                preference.getGoal(),
                preference.getFocusAreas(),
                preference.getDailyTargetType(),
                preference.getDailyTargetValue(),
                preference.getTimezone(),
                preference.getUpdatedAt());
    }

    private List<LearningGoal> normalizeFocusAreas(LearnerPreferenceInput input) {
        if (input.focusAreas() != null && !input.focusAreas().isEmpty()) {
            return input.focusAreas().stream()
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted()
                    .toList();
        }
        if (input.goal() != null) {
            return List.of(input.goal());
        }
        throw new IllegalArgumentException("At least one focus area is required");
    }
}
