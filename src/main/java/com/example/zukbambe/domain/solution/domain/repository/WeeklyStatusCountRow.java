package com.example.zukbambe.domain.solution.domain.repository;

import java.time.LocalDate;

public interface WeeklyStatusCountRow {
    // 그 주의 월요일
    LocalDate getWeekStart();

    String getStatus();

    Long getSubmissionCount();
}
