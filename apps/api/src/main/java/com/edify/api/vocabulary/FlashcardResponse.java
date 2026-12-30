package com.edify.api.vocabulary;

public enum FlashcardResponse {
    KNOWN,
    UNKNOWN,
    ALREADY_KNOWN,
    NOT_KNOWN,
    EASY,
    HARD;

    public boolean isKnownLike() {
        return this == KNOWN || this == ALREADY_KNOWN || this == EASY;
    }

    public boolean isUnknownLike() {
        return this == UNKNOWN || this == NOT_KNOWN || this == HARD;
    }

    public boolean isNewSessionResponse() {
        return this == KNOWN || this == UNKNOWN;
    }
}
