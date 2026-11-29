package com.example.zukbambe.domain.user.domain;

import com.example.zukbambe.domain.solution.domain.SubmissionCounts;

// 프로필, 학생 목록, 그룹 멤버 목록에 함께 나가는 유저의 풀이 기록
public record UserStats(long solvedCount, SubmissionCounts submissions) {

    public static final UserStats EMPTY = new UserStats(0, SubmissionCounts.EMPTY);

    public long submissionCount() {
        return submissions.totalCount();
    }

    public Double accuracy() {
        return submissions.accuracy();
    }
}
