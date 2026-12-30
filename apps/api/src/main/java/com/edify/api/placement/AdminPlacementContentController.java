package com.edify.api.placement;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.placement.dto.PlacementQuestionAdminResponse;

@RestController
@RequestMapping("/api/v1/admin/placement/questions")
public class AdminPlacementContentController {
    private final PlacementContentService contentService;

    public AdminPlacementContentController(PlacementContentService contentService) {
        this.contentService = contentService;
    }

    @PostMapping("/{id}/activate")
    public PlacementQuestionAdminResponse activate(@PathVariable String id) { return contentService.activate(id); }

    @PostMapping("/{id}/archive")
    public PlacementQuestionAdminResponse archive(@PathVariable String id) { return contentService.archive(id); }
}
