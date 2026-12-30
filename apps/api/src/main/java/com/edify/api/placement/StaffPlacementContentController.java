package com.edify.api.placement;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.placement.dto.PlacementAudioInput;
import com.edify.api.placement.dto.PlacementAudioResponse;
import com.edify.api.placement.dto.PlacementPassageInput;
import com.edify.api.placement.dto.PlacementPassageResponse;
import com.edify.api.placement.dto.PlacementQuestionAdminResponse;
import com.edify.api.placement.dto.PlacementQuestionInput;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/staff/placement")
public class StaffPlacementContentController {
    private final PlacementContentService contentService;

    public StaffPlacementContentController(PlacementContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/questions")
    public List<PlacementQuestionAdminResponse> questions() { return contentService.questions(); }

    @PostMapping("/questions")
    @ResponseStatus(HttpStatus.CREATED)
    public PlacementQuestionAdminResponse create(@Valid @RequestBody PlacementQuestionInput input) {
        return contentService.createQuestion(input);
    }

    @PutMapping("/questions/{id}")
    public PlacementQuestionAdminResponse update(@PathVariable String id, @Valid @RequestBody PlacementQuestionInput input) {
        return contentService.updateQuestion(id, input);
    }

    @GetMapping("/passages")
    public List<PlacementPassageResponse> passages() { return contentService.passages(); }

    @PutMapping("/passages/{id}")
    public PlacementPassageResponse savePassage(@PathVariable String id, @Valid @RequestBody PlacementPassageInput input) {
        return contentService.savePassage(id, input);
    }

    @GetMapping("/audios")
    public List<PlacementAudioResponse> audios() { return contentService.audios(); }

    @PutMapping("/audios/{id}")
    public PlacementAudioResponse saveAudio(@PathVariable String id, @Valid @RequestBody PlacementAudioInput input) {
        return contentService.saveAudio(id, input);
    }
}
