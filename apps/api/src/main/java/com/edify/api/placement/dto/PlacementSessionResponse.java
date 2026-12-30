package com.edify.api.placement.dto;

import java.util.UUID;

import com.edify.api.placement.PlacementSessionStatus;

public record PlacementSessionResponse(
        UUID sessionId,
        PlacementSessionStatus status,
        PlacementQuestionResponse nextQuestion,
        PlacementProgressResponse progress,
        PlacementResultResponse result) {
}
