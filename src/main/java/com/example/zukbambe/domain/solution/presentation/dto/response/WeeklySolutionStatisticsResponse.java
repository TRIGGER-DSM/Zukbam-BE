package com.example.zukbambe.domain.solution.presentation.dto.response;

import com.example.zukbambe.domain.solution.domain.SubmissionCounts;
import lombok.Builder;

import java.time.LocalDate;

@Builder
public record WeeklySolutionStatisticsResponse(
    LocalDate weekStart,
    LocalDate weekEnd,
    long totalCount,
    long acceptedCount,
    long wrongCount,
    Double accuracy
) {
    // weekStart는 월요일, weekEnd는 그 주의 일요일이다
    public static WeeklySolutionStatisticsResponse of(LocalDate weekStart, SubmissionCounts counts) {
        return WeeklySolutionStatisticsResponse.builder()
            .weekStart(weekStart)
            .weekEnd(weekStart.plusDays(6))
            .totalCount(counts.totalCount())
            .acceptedCount(counts.acceptedCount())
            .wrongCount(counts.wrongCount())
            .accuracy(counts.accuracy())
            .build();
    }
}
