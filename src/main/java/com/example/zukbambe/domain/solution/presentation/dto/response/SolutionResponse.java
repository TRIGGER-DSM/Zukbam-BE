package com.example.zukbambe.domain.solution.presentation.dto.response;

import com.example.zukbambe.domain.solution.domain.Solution;
import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record SolutionResponse(
    Long solutionId,
    Long problemId,
    String problemTitle,
    Long userId,
    String userName,
    Language language,
    String code,
    Long memoryUsage,
    Double time,
    Status status,
    LocalDateTime submittedAt
) {
    public static SolutionResponse of(Solution solution, boolean codeVisible) {
        return SolutionResponse.builder()
            .solutionId(solution.getSolutionId())
            .problemId(solution.getProblem().getProblemId())
            .problemTitle(solution.getProblem().getTitle())
            .userId(solution.getUser().getUserId())
            .userName(solution.getUser().getName())
            .language(solution.getLanguage())
            .code(codeVisible ? solution.getCode() : null)
            .memoryUsage(solution.getMemoryUsed())
            .time(solution.getTime())
            .status(solution.getStatus())
            .submittedAt(solution.getSubmittedAt())
            .build();
    }
}
