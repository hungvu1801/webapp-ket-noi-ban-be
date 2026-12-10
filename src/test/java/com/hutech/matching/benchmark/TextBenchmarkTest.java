package com.hutech.matching.benchmark;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextBenchmarkTest {

    private static final String MINH_ANH =
            "Mối quan hệ nghiêm túc Tìm người yêu lâu dài Thích cà phê và đọc sách";
    private static final String QUOC_BAO =
            "Mối quan hệ nghiêm túc Tìm người yêu lâu dài Dân IT, thích chạy bộ";
    private static final String THU_HA =
            "Kết bạn mới Mở rộng các mối quan hệ Yêu mèo, thích nấu ăn";

    @Test
    void identicalProfiles_areCompleteMatch() {
        BenchmarkScore score = TextBenchmark.score(MINH_ANH, MINH_ANH);
        assertThat(score.sklearn()).isEqualTo(1.0);
        assertThat(score.spacy()).isEqualTo(1.0);
        assertThat(score.bert()).isEqualTo(1.0);
        assertThat(score.percent()).isEqualTo(100.0);
    }

    @Test
    void emptyText_scoresZero() {
        assertThat(TextBenchmark.score("", MINH_ANH).percent()).isEqualTo(0.0);
        assertThat(TextBenchmark.score(null, null).percent()).isEqualTo(0.0);
    }

    @Test
    void score_isSymmetric() {
        assertThat(TextBenchmark.score(MINH_ANH, QUOC_BAO).percent())
                .isEqualTo(TextBenchmark.score(QUOC_BAO, MINH_ANH).percent());
    }

    @Test
    void sharedGoal_scoresHigherThanDifferentGoal() {
        double sameGoal = TextBenchmark.score(MINH_ANH, QUOC_BAO).percent();
        double otherGoal = TextBenchmark.score(MINH_ANH, THU_HA).percent();
        assertThat(sameGoal).isGreaterThan(otherGoal);
        assertThat(sameGoal).isLessThan(100.0);
    }
}
