package com.example.zukbambe.domain.solution.domain.enums;

import com.example.zukbambe.global.judge.enums.JudgeStatus;

public enum Status {
    PENDING,
    ACCEPTED,
    WRONG_ANSWER,
    TIME_LIMIT_EXCEEDED,
    RUNTIME_ERROR,
    COMPILE_ERROR,
    INTERNAL_ERROR;

    // 채점이 끝났는데 정답이 아닌 결과. 채점 중(PENDING)과 채점 서버 오류(INTERNAL_ERROR)는 학생의 오답으로 보지 않는다
    public boolean isWrong() {
        return this == WRONG_ANSWER || this == TIME_LIMIT_EXCEEDED || this == RUNTIME_ERROR || this == COMPILE_ERROR;
    }

    public static Status from(JudgeStatus judgeStatus) {
        return switch (judgeStatus) {
            case ACCEPTED -> ACCEPTED;
            case WRONG_ANSWER -> WRONG_ANSWER;
            case TIME_LIMIT_EXCEEDED -> TIME_LIMIT_EXCEEDED;
            case RUNTIME_ERROR -> RUNTIME_ERROR;
            case COMPILE_ERROR -> COMPILE_ERROR;
            case INTERNAL_ERROR -> INTERNAL_ERROR;
        };
    }
}
