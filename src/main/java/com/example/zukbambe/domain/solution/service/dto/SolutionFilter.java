package com.example.zukbambe.domain.solution.service.dto;

import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import lombok.Builder;

import java.time.LocalDate;

// 풀이 목록을 좁혀 볼 조건. null인 조건은 걸지 않는다. from, to는 그날을 포함한다
@Builder
public record SolutionFilter(
    Long problemId,
    String email,
    Status status,
    Language language,
    LocalDate from,
    LocalDate to,
    String problemTitle,
    Long groupId
) {
}
