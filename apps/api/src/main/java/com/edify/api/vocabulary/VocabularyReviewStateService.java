package com.edify.api.vocabulary;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.edify.api.user.User;
import com.edify.api.user.UserRepository;

@Service
public class VocabularyReviewStateService {

    private final VocabularyReviewStateRepository reviewStateRepository;
    private final UserRepository userRepository;

    public VocabularyReviewStateService(
            VocabularyReviewStateRepository reviewStateRepository,
            UserRepository userRepository) {
        this.reviewStateRepository = reviewStateRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public VocabularyReviewState record(UUID userId, VocabularyItem vocabularyItem, FlashcardResponse response) {
        VocabularyReviewState state = reviewStateRepository
                .findByUserIdAndVocabularyItem_Id(userId, vocabularyItem.getId())
                .orElseGet(() -> createState(userId, vocabularyItem));
        state.record(response);
        return reviewStateRepository.save(state);
    }

    @Transactional
    public VocabularyReviewState recordQuizResult(UUID userId, VocabularyItem vocabularyItem, boolean correct) {
        VocabularyReviewState state = reviewStateRepository
                .findByUserIdAndVocabularyItem_Id(userId, vocabularyItem.getId())
                .orElseGet(() -> createState(userId, vocabularyItem));
        state.recordQuizResult(correct);
        return reviewStateRepository.save(state);
    }

    private VocabularyReviewState createState(UUID userId, VocabularyItem vocabularyItem) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Current user was not found"));
        return new VocabularyReviewState(user, vocabularyItem);
    }
}
