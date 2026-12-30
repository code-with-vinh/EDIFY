package com.edify.api.placement;

public enum PlacementSkill {
    VOCABULARY,
    GRAMMAR,
    READING,
    LISTENING;

    public PlacementSkill next() {
        int nextIndex = ordinal() + 1;
        return nextIndex < values().length ? values()[nextIndex] : null;
    }
}
