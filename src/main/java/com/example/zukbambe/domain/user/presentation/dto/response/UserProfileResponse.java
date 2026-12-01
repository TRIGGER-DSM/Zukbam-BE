package com.example.zukbambe.domain.user.presentation.dto.response;

import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.domain.UserStats;
import com.example.zukbambe.domain.user.domain.enums.Role;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record UserProfileResponse(
    Long userId,
    String email,
    String name,
    Role role,
    Long xp,
    String rank,
    long solvedCount,
    long submissionCount,
    Double accuracy,
    StudentInfoResponse student,
    LocalDateTime createdAt
) {
    // accuracy는 채점이 끝난 제출이 없으면 null이다
    public static UserProfileResponse of(User user, UserStats stats, StudentInfoResponse student) {
        return UserProfileResponse.builder()
            .userId(user.getUserId())
            .email(user.getEmail())
            .name(user.getName())
            .role(user.getRole())
            .xp(user.getXp())
            .rank(user.getRank().getName())
            .solvedCount(stats.solvedCount())
            .submissionCount(stats.submissionCount())
            .accuracy(stats.accuracy())
            .student(student)
            .createdAt(user.getCreatedAt())
            .build();
    }
}
