package com.example.zukbambe.domain.solution.presentation.dto.response;

import com.example.zukbambe.domain.solution.domain.SubmissionCounts;
import lombok.Builder;

import java.util.List;

@Builder
public record SolutionStatisticsResponse(
    long totalCount,
    long acceptedCount,
    long wrongCount,
    Double accuracy,
    List<WeeklySolutionStatisticsResponse> weekly
) {
    public static SolutionStatisticsResponse of(SubmissionCounts total, List<WeeklySolutionStatisticsResponse> weekly) {
        return SolutionStatisticsResponse.builder()
            .totalCount(total.totalCount())
            .acceptedCount(total.acceptedCount())
            .wrongCount(total.wrongCount())
            .accuracy(total.accuracy())
            .weekly(weekly)
            .build();
    }
}
