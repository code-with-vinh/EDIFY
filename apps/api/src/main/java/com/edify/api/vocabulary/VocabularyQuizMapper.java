package com.edify.api.vocabulary;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Comparator;

import org.springframework.stereotype.Component;

import com.edify.api.vocabulary.dto.VocabularyQuizAnswerOptionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizQuestionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizResultResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizReviewItemResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizSessionResponse;
import com.edify.api.vocabulary.dto.VocabularyQuizWrongWordResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class VocabularyQuizMapper {

    private static final TypeReference<List<VocabularyQuizAnswerOptionResponse>> OPTIONS_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final VocabularyReviewStateRepository reviewStateRepository;

    public VocabularyQuizMapper(VocabularyReviewStateRepository reviewStateRepository) {
        this.reviewStateRepository = reviewStateRepository;
    }

    public VocabularyQuizSessionResponse toSessionResponse(VocabularyQuizSession session) {
        boolean completed = session.getStatus() == VocabularyQuizSessionStatus.COMPLETED;
        return new VocabularyQuizSessionResponse(
                session.getId(),
                session.getDirection(),
                session.getWordType(),
                session.getLevel(),
                session.getTopic(),
                session.getWordSource(),
                session.getRequestedCount(),
                session.getActualCount(),
                session.getStatus(),
                session.getScorePercent(),
                session.getCorrectCount(),
                session.getWrongCount(),
                session.getOriginalSession() == null ? null : session.getOriginalSession().getId(),
                session.getStartedAt(),
                session.getCompletedAt(),
                session.getQuestions().stream()
                        .sorted(Comparator.comparingInt(VocabularyQuizQuestion::getOrderIndex))
                        .map(question -> toQuestionResponse(question, completed))
                        .toList());
    }

    public VocabularyQuizResultResponse toResultResponse(VocabularyQuizSession session) {
        return toResultResponse(session, 0, 0);
    }

    public VocabularyQuizResultResponse toResultResponse(VocabularyQuizSession session, int xpEarned, int nonLaEarned) {
        VocabularyQuizSessionResponse sessionResponse = toSessionResponse(session);
        List<VocabularyQuizReviewItemResponse> reviewItems = session.getQuestions().stream()
                .sorted(Comparator.comparingInt(VocabularyQuizQuestion::getOrderIndex))
                .map(this::toReviewItem)
                .toList();
        List<VocabularyQuizWrongWordResponse> wrongWords = session.getQuestions().stream()
                .filter(question -> Boolean.FALSE.equals(question.isCorrect()))
                .map(this::toWrongWord)
                .toList();
        return new VocabularyQuizResultResponse(sessionResponse, reviewItems, wrongWords, xpEarned, nonLaEarned);
    }

    public String optionsJson(List<VocabularyQuizAnswerOptionResponse> options) {
        try {
            return objectMapper.writeValueAsString(options);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Could not serialize vocabulary quiz options", ex);
        }
    }

    public List<VocabularyQuizAnswerOptionResponse> options(String optionsJson) {
        try {
            return objectMapper.readValue(optionsJson, OPTIONS_TYPE);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Could not read vocabulary quiz options", ex);
        }
    }

    private VocabularyQuizQuestionResponse toQuestionResponse(VocabularyQuizQuestion question, boolean completed) {
        return new VocabularyQuizQuestionResponse(
                question.getId(),
                question.getVocabularyItem().getId(),
                question.getQuestionType(),
                question.getQuestionText(),
                options(question.getOptionsJson()),
                question.getSelectedAnswer(),
                completed ? question.isCorrect() : null,
                completed ? question.getCorrectAnswer() : null,
                question.getOrderIndex(),
                question.getAnsweredAt());
    }

    private VocabularyQuizReviewItemResponse toReviewItem(VocabularyQuizQuestion question) {
        VocabularyItem item = question.getVocabularyItem();
        Map<String, String> optionTextById = options(question.getOptionsJson()).stream()
                .collect(java.util.stream.Collectors.toMap(
                        VocabularyQuizAnswerOptionResponse::id,
                        VocabularyQuizAnswerOptionResponse::text));
        return new VocabularyQuizReviewItemResponse(
                question.getId(),
                item.getId(),
                question.getQuestionText(),
                optionTextById.get(question.getSelectedAnswer()),
                question.getCorrectAnswer(),
                Boolean.TRUE.equals(question.isCorrect()),
                item.getExampleSentence(),
                item.getExampleSentenceMeaning());
    }

    private VocabularyQuizWrongWordResponse toWrongWord(VocabularyQuizQuestion question) {
        VocabularyItem item = question.getVocabularyItem();
        Optional<VocabularyReviewState> state = reviewStateRepository.findByUserIdAndVocabularyItem_Id(
                question.getSession().getUser().getId(),
                item.getId());
        return new VocabularyQuizWrongWordResponse(
                item.getId(),
                item.getWord(),
                item.getMeaning(),
                state.map(VocabularyReviewState::getMasteryScore).orElse(null),
                state.map(VocabularyReviewState::getStatus).map(Enum::name).orElse(null));
    }
}
