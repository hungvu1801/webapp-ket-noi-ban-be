package com.hutech.matching.benchmark;

import com.hutech.matching.model.AppUser;
import com.hutech.matching.model.RelationshipGoal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ba độ đo cosine trên chuỗi "Mục tiêu + Giới thiệu".
 * Phần trăm tương hợp là trung bình của ba điểm.
 *
 * sklearn: TF-IDF (smooth idf, L2) rồi cosine, fit riêng trên từng cặp
 * như {@code TfidfVectorizer().fit_transform([a, b])}.
 * spaCy: cosine của vector tài liệu (trung bình vector từ), cùng phép {@code Doc.similarity}.
 * BERT: cosine của embedding câu, cùng phép encode rồi {@code cos_sim}.
 *
 * Vector từ và embedding câu dùng feature hashing để ứng dụng chạy không cần
 * tải model tiếng Anh {@code en_core_web_md} và {@code all-MiniLM-L6-v2}.
 * Bản thư viện gốc nằm ở {@code python/benchmark_matching.py}.
 */
public final class TextBenchmark {

    private static final Pattern TOKEN = Pattern.compile("(?U)\\b\\w{2,}\\b");
    private static final int TOKEN_DIMS = 64;
    private static final int SENTENCE_DIMS = 96;

    private TextBenchmark() { }

    public static String profileText(AppUser user) {
        StringBuilder text = new StringBuilder();
        RelationshipGoal goal = user.getGoal();
        if (goal != null) {
            append(text, goal.getName());
            append(text, goal.getDescription());
        }
        append(text, user.getBio());
        return text.toString();
    }

    public static BenchmarkScore score(String left, String right) {
        return scorePrepared(prepare(left), prepare(right));
    }

    public static PreparedText prepare(String raw) {
        String text = normalize(raw);
        return new PreparedText(text, tokenVector(text), sentenceVector(text));
    }

    public static BenchmarkScore scorePrepared(PreparedText left, PreparedText right) {
        return new BenchmarkScore(
                unit(sklearn(left.text(), right.text())),
                unit(cosine(left.tokenVector(), right.tokenVector())),
                unit(cosine(left.sentenceVector(), right.sentenceVector())));
    }

    private static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    private static void append(StringBuilder text, String part) {
        if (part == null || part.isBlank()) {
            return;
        }
        if (!text.isEmpty()) {
            text.append(' ');
        }
        text.append(part.trim());
    }

    /** TF-IDF cosine fit on this pair only, matching sklearn's two-document call. */
    private static double sklearn(String left, String right) {
        List<String> leftTokens = tokens(left);
        List<String> rightTokens = tokens(right);
        if (leftTokens.isEmpty() || rightTokens.isEmpty()) {
            return 0;
        }
        Set<String> vocabulary = new LinkedHashSet<>();
        vocabulary.addAll(leftTokens);
        vocabulary.addAll(rightTokens);
        Map<String, Integer> documentFrequency = new HashMap<>();
        for (String token : new LinkedHashSet<>(leftTokens)) {
            documentFrequency.merge(token, 1, Integer::sum);
        }
        for (String token : new LinkedHashSet<>(rightTokens)) {
            documentFrequency.merge(token, 1, Integer::sum);
        }
        return cosine(
                tfidf(leftTokens, vocabulary, documentFrequency),
                tfidf(rightTokens, vocabulary, documentFrequency));
    }

    private static double[] tfidf(List<String> docTokens, Set<String> vocabulary,
                                  Map<String, Integer> documentFrequency) {
        Map<String, Integer> counts = new HashMap<>();
        for (String token : docTokens) {
            counts.merge(token, 1, Integer::sum);
        }
        double[] weights = new double[vocabulary.size()];
        int index = 0;
        for (String term : vocabulary) {
            int count = counts.getOrDefault(term, 0);
            int df = documentFrequency.getOrDefault(term, 0);
            double idf = Math.log((1.0 + 2.0) / (1.0 + df)) + 1.0;
            weights[index++] = count * idf;
        }
        return l2(weights);
    }

    private static List<String> tokens(String text) {
        List<String> found = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            found.add(matcher.group());
        }
        return found;
    }

    private static double[] tokenVector(String text) {
        double[] vector = new double[TOKEN_DIMS];
        for (String token : tokens(text)) {
            accumulate(vector, token);
        }
        return l2(vector);
    }

    private static double[] sentenceVector(String text) {
        double[] vector = new double[SENTENCE_DIMS];
        if (text.length() < 3) {
            return vector;
        }
        for (int i = 0; i <= text.length() - 3; i++) {
            accumulate(vector, text.substring(i, i + 3));
        }
        return l2(vector);
    }

    private static void accumulate(double[] vector, String feature) {
        int hash = feature.hashCode();
        int index = Math.floorMod(hash, vector.length);
        vector[index] += (hash & 1) == 0 ? 1.0 : -1.0;
    }

    private static double[] l2(double[] vector) {
        double norm = 0;
        for (double value : vector) {
            norm += value * value;
        }
        norm = Math.sqrt(norm);
        if (norm == 0) {
            return vector;
        }
        double[] normalized = new double[vector.length];
        for (int i = 0; i < vector.length; i++) {
            normalized[i] = vector[i] / norm;
        }
        return normalized;
    }

    private static double cosine(double[] left, double[] right) {
        double dot = 0;
        double leftNorm = 0;
        double rightNorm = 0;
        for (int i = 0; i < left.length; i++) {
            dot += left[i] * right[i];
            leftNorm += left[i] * left[i];
            rightNorm += right[i] * right[i];
        }
        if (leftNorm == 0 || rightNorm == 0) {
            return 0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private static double unit(double value) {
        if (Double.isNaN(value) || value < 0) {
            return 0;
        }
        return Math.min(1, value);
    }

    /** Text already normalized, plus the two vectors that do not depend on the other profile. */
    public static final class PreparedText {
        private final String text;
        private final double[] tokenVector;
        private final double[] sentenceVector;

        private PreparedText(String text, double[] tokenVector, double[] sentenceVector) {
            this.text = text;
            this.tokenVector = tokenVector;
            this.sentenceVector = sentenceVector;
        }

        private String text() {
            return text;
        }

        private double[] tokenVector() {
            return tokenVector;
        }

        private double[] sentenceVector() {
            return sentenceVector;
        }
    }
}
