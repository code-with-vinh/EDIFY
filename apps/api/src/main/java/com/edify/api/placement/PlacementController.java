package com.edify.api.placement;

import java.util.List;
import java.util.UUID;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.placement.dto.PlacementAnswerRequest;
import com.edify.api.placement.dto.PlacementAnswerResponse;
import com.edify.api.placement.dto.PlacementResultResponse;
import com.edify.api.placement.dto.PlacementSessionResponse;
import com.edify.api.placement.dto.StartPlacementRequest;
import com.edify.api.security.CurrentUser;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/me/placement")
public class PlacementController {
    private final PlacementService placementService;

    public PlacementController(PlacementService placementService) {
        this.placementService = placementService;
    }

    @PostMapping("/sessions")
    public PlacementSessionResponse start(
            @AuthenticationPrincipal CurrentUser currentUser,
            @RequestBody(required = false) StartPlacementRequest request) {
        return placementService.startOrResume(currentUser.id(), request == null ? null : request.selfEstimatedLevel());
    }

    @GetMapping("/sessions/current")
    public PlacementSessionResponse current(@AuthenticationPrincipal CurrentUser currentUser) {
        return placementService.current(currentUser.id());
    }

    @PostMapping("/sessions/{sessionId}/answers")
    public PlacementAnswerResponse answer(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable UUID sessionId,
            @Valid @RequestBody PlacementAnswerRequest request) {
        return placementService.answer(currentUser.id(), sessionId, request);
    }

    @GetMapping("/sessions/{sessionId}/result")
    public PlacementResultResponse result(
            @AuthenticationPrincipal CurrentUser currentUser,
            @PathVariable UUID sessionId) {
        return placementService.result(currentUser.id(), sessionId);
    }

    @GetMapping("/history")
    public List<PlacementResultResponse> history(@AuthenticationPrincipal CurrentUser currentUser) {
        return placementService.history(currentUser.id());
    }

    @PostMapping("/retake")
    public PlacementSessionResponse retake(@AuthenticationPrincipal CurrentUser currentUser) {
        return placementService.retake(currentUser.id());
    }
}
