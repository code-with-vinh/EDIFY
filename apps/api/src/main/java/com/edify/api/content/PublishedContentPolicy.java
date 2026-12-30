package com.edify.api.content;

import org.springframework.stereotype.Component;

import com.edify.api.common.AccessLabel;
import com.edify.api.common.PublishStatus;

@Component
public class PublishedContentPolicy {

    public boolean isLearnerVisible(PublishStatus publishStatus) {
        return publishStatus == PublishStatus.PUBLISHED;
    }

    public boolean isLearnerVisible(PublishStatus publishStatus, AccessLabel accessLabel, boolean premiumActive) {
        return publishStatus == PublishStatus.PUBLISHED
                && (accessLabel == AccessLabel.FREE || premiumActive);
    }
}
