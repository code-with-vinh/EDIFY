package com.edify.api.vocabulary;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.edify.api.common.AccessLabel;
import com.edify.api.content.PublishedContentPolicy;
import com.edify.api.exception.PremiumRequiredException;
import com.edify.api.subscription.application.PremiumAccessService;

@Service
public class VocabularyAccessService {

    private final VocabularyItemRepository vocabularyItemRepository;
    private final PublishedContentPolicy publishedContentPolicy;
    private final PremiumAccessService premiumAccessService;

    public VocabularyAccessService(
            VocabularyItemRepository vocabularyItemRepository,
            PublishedContentPolicy publishedContentPolicy,
            PremiumAccessService premiumAccessService) {
        this.vocabularyItemRepository = vocabularyItemRepository;
        this.publishedContentPolicy = publishedContentPolicy;
        this.premiumAccessService = premiumAccessService;
    }

    public boolean isAccessible(UUID userId, VocabularyItem item) {
        return item != null
                && publishedContentPolicy.isLearnerVisible(item.getPublishStatus())
                && (item.getAccessLabel() == AccessLabel.FREE || premiumAccessService.hasActivePremium(userId));
    }

    public boolean hasPremium(UUID userId) {
        return premiumAccessService.hasActivePremium(userId);
    }

    public VocabularyItem requirePublished(Long vocabularyItemId) {
        return vocabularyItemRepository.findById(vocabularyItemId)
                .filter(item -> publishedContentPolicy.isLearnerVisible(item.getPublishStatus()))
                .orElseThrow(() -> new IllegalArgumentException("Published vocabulary item was not found"));
    }

    public VocabularyItem requireAccessible(UUID userId, Long vocabularyItemId) {
        VocabularyItem item = requirePublished(vocabularyItemId);
        requireAccessible(userId, item);
        return item;
    }

    public void requireAccessible(UUID userId, VocabularyItem item) {
        if (!isAccessible(userId, item)) {
            throw new PremiumRequiredException("Premium vocabulary requires an active subscription");
        }
    }
}
