package com.edify.api.personalization;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.personalization.dto.VocabularyReviewItemResponse;
import com.edify.api.user.User;
import com.edify.api.vocabulary.VocabularyItem;

@Service
public class VocabularyReviewService {

    private final VocabularyReviewItemRepository reviewRepository;
    private final StudyActivityService studyActivityService;

    public VocabularyReviewService(
            VocabularyReviewItemRepository reviewRepository,
            StudyActivityService studyActivityService) {
        this.reviewRepository = reviewRepository;
        this.studyActivityService = studyActivityService;
    }

    @Transactional(readOnly = true)
    public List<VocabularyReviewItemResponse> due(UUID userId) {
        return reviewRepository.findByUserIdAndDueDateLessThanEqualOrderByDueDateAsc(userId, LocalDate.now()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public VocabularyReviewItemResponse record(UUID userId, Long id, ReviewResult result) {
        VocabularyReviewItem item = reviewRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new IllegalArgumentException("Vocabulary review item was not found"));
        item.record(result, LocalDate.now());
        studyActivityService.record(
                userId,
                LearningActivityType.VOCABULARY_REVIEWED,
                LearningModule.VOCABULARY,
                PersonalizationContentType.VOCABULARY,
                item.getVocabularyItem().getId(),
                item.getVocabularyItem().getWord(),
                "Reviewed vocabulary: " + item.getVocabularyItem().getWord(),
                null,
                "{\"result\":\"" + result.name() + "\"}");
        return toResponse(reviewRepository.save(item));
    }

    @Transactional
    public void scheduleLearned(User user, VocabularyItem vocabularyItem) {
        if (reviewRepository.existsByUserIdAndVocabularyItem_Id(user.getId(), vocabularyItem.getId())) {
            return;
        }
        reviewRepository.save(new VocabularyReviewItem(user, vocabularyItem, LocalDate.now().plusDays(1)));
    }

    private VocabularyReviewItemResponse toResponse(VocabularyReviewItem item) {
        return new VocabularyReviewItemResponse(
                item.getId(),
                item.getVocabularyItem().getId(),
                item.getVocabularyItem().getWord(),
                item.getVocabularyItem().getMeaning(),
                item.getDueDate(),
                item.getLastReviewResult(),
                item.getNextReviewIntervalDays(),
                item.getReviewCount());
    }
}
