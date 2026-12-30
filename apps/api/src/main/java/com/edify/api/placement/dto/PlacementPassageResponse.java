package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;

public record PlacementPassageResponse(String id, LearnerLevel level, String title, String content, String source) {
}
