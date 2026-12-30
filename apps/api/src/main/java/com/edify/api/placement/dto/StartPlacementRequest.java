package com.edify.api.placement.dto;

import com.edify.api.personalization.LearnerLevel;

public record StartPlacementRequest(LearnerLevel selfEstimatedLevel) {
}
