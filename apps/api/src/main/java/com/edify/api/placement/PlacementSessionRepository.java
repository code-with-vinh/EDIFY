package com.edify.api.placement;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PlacementSessionRepository extends JpaRepository<PlacementSession, UUID> {
    Optional<PlacementSession> findByUserIdAndStatus(UUID userId, PlacementSessionStatus status);
    Optional<PlacementSession> findFirstByUserIdAndStatusOrderByFinishedAtDesc(UUID userId, PlacementSessionStatus status);
    List<PlacementSession> findByUserIdAndStatusOrderByFinishedAtDesc(UUID userId, PlacementSessionStatus status);
}
