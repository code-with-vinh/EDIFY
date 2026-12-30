package com.edify.api.personalization;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LearnerPreferenceRepository extends JpaRepository<LearnerPreference, Long> {

    Optional<LearnerPreference> findByUserId(UUID userId);
}
