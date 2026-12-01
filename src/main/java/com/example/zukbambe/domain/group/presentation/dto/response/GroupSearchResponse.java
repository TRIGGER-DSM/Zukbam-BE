package com.example.zukbambe.domain.group.presentation.dto.response;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.user.domain.User;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record GroupSearchResponse(
    Long groupId,
    String title,
    String introduce,
    GroupType type,
    long memberCount,
    Long ownerId,
    String ownerName,
    LocalDateTime createdAt
) {
    public static GroupSearchResponse of(Group group, long memberCount, User owner) {
        return GroupSearchResponse.builder()
            .groupId(group.getGroupId())
            .title(group.getTitle())
            .introduce(group.getIntroduce())
            .type(group.getType())
            .memberCount(memberCount)
            .ownerId(owner == null ? null : owner.getUserId())
            .ownerName(owner == null ? null : owner.getName())
            .createdAt(group.getCreatedAt())
            .build();
    }
}
