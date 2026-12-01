package com.example.zukbambe.domain.student.presentation.dto.response;

import lombok.Builder;
import org.springframework.data.domain.Page;

import java.util.List;

@Builder
public record StudentListResponse(
    List<StudentSummaryResponse> students,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public static StudentListResponse of(Page<?> page, List<StudentSummaryResponse> students) {
        return StudentListResponse.builder()
            .students(students)
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .build();
    }
}
