package com.edify.api.placement;

public record PlacementLevelScore(int correct, int total) {
    public double accuracy() { return total == 0 ? 0 : (double) correct / total; }
}
