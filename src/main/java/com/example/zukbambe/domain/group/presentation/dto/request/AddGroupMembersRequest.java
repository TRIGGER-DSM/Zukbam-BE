package com.example.zukbambe.domain.group.presentation.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AddGroupMembersRequest(
    @NotEmpty(message = "추가할 유저 ID는 1개 이상이어야 합니다.")
    @Size(max = 500, message = "한 번에 500명까지 추가할 수 있습니다.")
    List<@NotNull(message = "유저 ID는 null일 수 없습니다.") Long> userIds
) {
}
