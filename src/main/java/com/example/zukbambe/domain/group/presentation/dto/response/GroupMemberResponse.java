package com.example.zukbambe.domain.group.presentation.dto.response;

import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.enums.GroupRole;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.domain.UserStats;
import com.example.zukbambe.domain.user.presentation.dto.response.StudentInfoResponse;
import lombok.Builder;

import java.time.LocalDateTime;

@Builder
public record GroupMemberResponse(
    Long userId,
    String name,
    String email,
    GroupRole role,
    LocalDateTime joinedAt,
    StudentInfoResponse student,
    String rankName,
    Long xp,
    long solvedCount,
    long submissionCount,
    Double accuracy
) {
    // 선생님은 학생 정보가 없어서 student가 null이고, accuracy는 채점이 끝난 제출이 없으면 null이다
    public static GroupMemberResponse of(GroupMember member, StudentInfoResponse student, UserStats stats) {
        User user = member.getUser();
        return GroupMemberResponse.builder()
            .userId(user.getUserId())
            .name(user.getName())
            .email(user.getEmail())
            .role(member.getRole())
            .joinedAt(member.getJoinedAt())
            .student(student)
            .rankName(user.getRank().getName())
            .xp(user.getXp())
            .solvedCount(stats.solvedCount())
            .submissionCount(stats.submissionCount())
            .accuracy(stats.accuracy())
            .build();
    }
}
