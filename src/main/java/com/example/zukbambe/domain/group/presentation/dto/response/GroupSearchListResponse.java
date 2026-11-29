package com.example.zukbambe.domain.group.presentation.dto.response;

import lombok.Builder;
import org.springframework.data.domain.Page;

import java.util.List;

@Builder
public record GroupSearchListResponse(
    List<GroupSearchResponse> groups,
    int page,
    int size,
    long totalElements,
    int totalPages
) {
    public static GroupSearchListResponse of(Page<?> page, List<GroupSearchResponse> groups) {
        return GroupSearchListResponse.builder()
            .groups(groups)
            .page(page.getNumber())
            .size(page.getSize())
            .totalElements(page.getTotalElements())
            .totalPages(page.getTotalPages())
            .build();
    }
}
