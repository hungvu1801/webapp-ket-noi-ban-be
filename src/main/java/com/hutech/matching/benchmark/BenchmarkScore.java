package com.hutech.matching.benchmark;

/**
 * Ba điểm cosine trên cùng một cặp hồ sơ, mỗi điểm nằm trong [0, 1].
 * Phần trăm tương hợp là trung bình của ba điểm.
 */
public record BenchmarkScore(double sklearn, double spacy, double bert) {

    public double percent() {
        double average = (sklearn + spacy + bert) / 3.0;
        double rounded = Math.round(average * 1000.0) / 10.0;
        if (rounded < 0) {
            return 0;
        }
        return Math.min(100, rounded);
    }
}
