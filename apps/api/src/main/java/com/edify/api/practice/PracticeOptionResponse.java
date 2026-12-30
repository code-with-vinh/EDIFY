package com.edify.api.practice;

public record PracticeOptionResponse(String key, String text) {
    static PracticeOptionResponse from(PracticeOption option) {
        return new PracticeOptionResponse(option.getOptionKey(), option.getOptionText());
    }
}
