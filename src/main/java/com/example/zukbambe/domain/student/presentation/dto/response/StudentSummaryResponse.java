package com.example.zukbambe.domain.student.presentation.dto.response;

import com.example.zukbambe.domain.student.domain.Student;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.domain.UserStats;
import com.example.zukbambe.domain.user.presentation.dto.response.StudentInfoResponse;
import lombok.Builder;

@Builder
public record StudentSummaryResponse(
    Long userId,
    String name,
    String email,
    StudentInfoResponse student,
    String rankName,
    Long xp,
    long solvedCount,
    long submissionCount,
    Double accuracy,
    int currentStreak,
    int maxStreak
) {
    // accuracy는 채점이 끝난 제출이 없으면 null이다
    public static StudentSummaryResponse of(Student student, UserStats stats, int currentStreak, int maxStreak) {
        User user = student.getUser();
        return StudentSummaryResponse.builder()
            .userId(user.getUserId())
            .name(user.getName())
            .email(user.getEmail())
            .student(StudentInfoResponse.from(student))
            .rankName(user.getRank().getName())
            .xp(user.getXp())
            .solvedCount(stats.solvedCount())
            .submissionCount(stats.submissionCount())
            .accuracy(stats.accuracy())
            .currentStreak(currentStreak)
            .maxStreak(maxStreak)
            .build();
    }
}
