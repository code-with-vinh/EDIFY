package com.edify.api.practice;

import java.util.List;

public record PracticeQuestionResponse(
        Long id,
        PracticeSkill skill,
        String title,
        String prompt,
        String passage,
        String audioUrl,
        String difficulty,
        String explanation,
        String correctOptionKey,
        List<PracticeOptionResponse> options) {

    static PracticeQuestionResponse from(PracticeQuestion question) {
        return new PracticeQuestionResponse(
                question.getId(),
                question.getSkill(),
                question.getTitle(),
                question.getPrompt(),
                question.getPassage(),
                question.getAudioUrl(),
                question.getDifficulty(),
                question.getExplanation(),
                question.getCorrectOptionKey(),
                question.getOptions().stream().map(PracticeOptionResponse::from).toList());
    }
}
