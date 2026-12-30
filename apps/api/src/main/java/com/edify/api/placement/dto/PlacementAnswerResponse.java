package com.edify.api.placement.dto;

public record PlacementAnswerResponse(
        boolean correct,
        String explanation,
        String transcript,
        PlacementSessionResponse session) {
}
