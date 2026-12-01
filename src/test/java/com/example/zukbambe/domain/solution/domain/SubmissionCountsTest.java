package com.example.zukbambe.domain.solution.domain;

import com.example.zukbambe.domain.solution.domain.enums.Status;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class SubmissionCountsTest {

    @Test
    void 틀렸습니다_시간_초과_런타임_에러_컴파일_에러는_오답이다() {
        assertThat(Arrays.stream(Status.values()).filter(Status::isWrong))
            .containsExactlyInAnyOrder(
                Status.WRONG_ANSWER, Status.TIME_LIMIT_EXCEEDED, Status.RUNTIME_ERROR, Status.COMPILE_ERROR
            );
    }

    @Test
    void 채점_중이거나_채점_서버_오류인_제출은_전체_제출_수에만_들어간다() {
        SubmissionCounts counts = SubmissionCounts.of(Status.PENDING, 2)
            .plus(SubmissionCounts.of(Status.INTERNAL_ERROR, 3));

        assertThat(counts).isEqualTo(new SubmissionCounts(5, 0, 0));
        assertThat(counts.accuracy()).isNull();
    }

    @Test
    void 정답률은_정답_나누기_정답과_오답의_합이다() {
        SubmissionCounts counts = SubmissionCounts.of(Status.ACCEPTED, 2)
            .plus(SubmissionCounts.of(Status.COMPILE_ERROR, 1))
            .plus(SubmissionCounts.of(Status.PENDING, 4));

        assertThat(counts).isEqualTo(new SubmissionCounts(7, 2, 1));
        assertThat(counts.accuracy()).isEqualTo(66.7);
    }

    @Test
    void 정답률은_소수_첫째_자리까지_반올림한다() {
        assertThat(new SubmissionCounts(8, 1, 7).accuracy()).isEqualTo(12.5);
        assertThat(new SubmissionCounts(3, 1, 2).accuracy()).isEqualTo(33.3);
        assertThat(new SubmissionCounts(1, 1, 0).accuracy()).isEqualTo(100.0);
        assertThat(new SubmissionCounts(1, 0, 1).accuracy()).isEqualTo(0.0);
    }

    @Test
    void 제출이_없으면_정답률은_null이다() {
        assertThat(SubmissionCounts.EMPTY.accuracy()).isNull();
    }
}
