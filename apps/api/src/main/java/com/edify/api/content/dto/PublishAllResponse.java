package com.edify.api.content.dto;

import java.util.List;

public record PublishAllResponse(
        int publishedCount,
        int deletedInvalidCount,
        List<PublishResponse> published,
        List<Long> deletedInvalidIds
) {
}
