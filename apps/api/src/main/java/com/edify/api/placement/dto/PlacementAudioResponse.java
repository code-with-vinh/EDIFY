package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;

public record PlacementAudioResponse(
        String id, LearnerLevel level, String title, String audioUrl, String transcript,
        String source, String credit, int durationSec) {
}
