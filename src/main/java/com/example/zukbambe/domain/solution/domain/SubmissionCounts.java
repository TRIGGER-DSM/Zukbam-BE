package com.example.zukbambe.domain.solution.domain;

import com.example.zukbambe.domain.solution.domain.enums.Status;

// 제출 수와 정답·오답 수. 채점 중(PENDING)이거나 채점 서버 오류(INTERNAL_ERROR)인 제출은 전체 제출 수에만 들어간다
public record SubmissionCounts(long totalCount, long acceptedCount, long wrongCount) {

    public static final SubmissionCounts EMPTY = new SubmissionCounts(0, 0, 0);

    public static SubmissionCounts of(Status status, long count) {
        return new SubmissionCounts(
            count,
            status == Status.ACCEPTED ? count : 0,
            status.isWrong() ? count : 0
        );
    }

    public SubmissionCounts plus(SubmissionCounts other) {
        return new SubmissionCounts(
            totalCount + other.totalCount,
            acceptedCount + other.acceptedCount,
            wrongCount + other.wrongCount
        );
    }

    // 정답 / (정답 + 오답)을 백분율로 소수 첫째 자리까지 반올림한다. 채점이 끝난 제출이 없으면 null이다
    public Double accuracy() {
        long graded = acceptedCount + wrongCount;
        if (graded == 0) {
            return null;
        }
        return Math.round(acceptedCount * 1000.0 / graded) / 10.0;
    }
}
