package com.edify.api.content;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.edify.api.content.dto.PublishAllResponse;
import com.edify.api.content.dto.PublishResponse;

@RestController
@RequestMapping("/api/v1/admin/content")
public class AdminContentController {

    private final ContentWorkflowService contentWorkflowService;

    public AdminContentController(ContentWorkflowService contentWorkflowService) {
        this.contentWorkflowService = contentWorkflowService;
    }

    @PostMapping("/{contentType}/{id}/publish")
    public PublishResponse publish(@PathVariable String contentType, @PathVariable Long id) {
        return contentWorkflowService.publish(contentType, id);
    }

    @PostMapping("/{contentType}/publish-all")
    public PublishAllResponse publishAll(@PathVariable String contentType) {
        return contentWorkflowService.publishAllValidDrafts(contentType);
    }

    @DeleteMapping("/{contentType}/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archive(@PathVariable String contentType, @PathVariable Long id) {
        contentWorkflowService.archive(contentType, id);
    }
}
