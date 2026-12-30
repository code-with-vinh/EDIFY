package com.edify.api.content.dto;

import com.edify.api.common.PublishStatus;

public record PublishResponse(
        Long id,
        String contentType,
        PublishStatus publishStatus
) {
}
