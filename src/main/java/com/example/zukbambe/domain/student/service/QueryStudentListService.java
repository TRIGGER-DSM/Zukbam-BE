package com.example.zukbambe.domain.student.service;

import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.streak.domain.Streak;
import com.example.zukbambe.domain.streak.domain.repository.StreakRepository;
import com.example.zukbambe.domain.student.domain.Student;
import com.example.zukbambe.domain.student.domain.repository.StudentRepository;
import com.example.zukbambe.domain.student.presentation.dto.response.StudentListResponse;
import com.example.zukbambe.domain.student.presentation.dto.response.StudentSummaryResponse;
import com.example.zukbambe.domain.user.domain.UserStats;
import com.example.zukbambe.domain.user.facade.UserStatsFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QueryStudentListService {

    private static final Pattern STUDENT_CODE = Pattern.compile("\\d{4}");

    private final StudentRepository studentRepository;
    private final StreakRepository streakRepository;
    private final UserStatsFacade userStatsFacade;
    private final GroupFacade groupFacade;
    private final Clock clock;

    @Transactional(readOnly = true)
    public StudentListResponse execute(String keyword, Long groupId, int page, int size) {
        if (groupId != null) {
            groupFacade.getGroupById(groupId);
        }

        Page<Student> students = search(keyword == null ? "" : keyword.trim(), groupId, PageRequest.of(page, size));
        List<Long> userIds = students.getContent().stream().map(Student::getUserId).toList();

        // 학생마다 따로 조회하지 않도록 이 페이지 학생들의 풀이 기록과 스트릭을 한 번에 가져온다
        Map<Long, UserStats> statsByUserId = userStatsFacade.getStats(userIds);
        Map<Long, Streak> streakByUserId = streakRepository.findAllById(userIds).stream()
            .collect(Collectors.toMap(Streak::getUserId, Function.identity()));
        LocalDate today = LocalDate.now(clock);

        return StudentListResponse.of(students, students.getContent().stream()
            .map(student -> {
                // 아직 한 문제도 풀지 않은 학생은 스트릭 row가 없다
                Streak streak = streakByUserId.get(student.getUserId());
                return StudentSummaryResponse.of(
                    student,
                    statsByUserId.get(student.getUserId()),
                    streak == null ? 0 : streak.getCurrentStreak(today),
                    streak == null ? 0 : streak.getMaxStreak()
                );
            })
            .toList());
    }

    // 유저 검색과 같이 숫자 4자리(학년, 반, 번호 두 자리)면 학번으로, 아니면 이름으로 찾는다
    private Page<Student> search(String keyword, Long groupId, PageRequest pageRequest) {
        if (STUDENT_CODE.matcher(keyword).matches()) {
            int code = Integer.parseInt(keyword);
            return studentRepository.search(
                null, (short) (code / 1000), (short) (code / 100 % 10), (short) (code % 100), groupId, pageRequest
            );
        }
        return studentRepository.search(keyword.isEmpty() ? null : keyword, null, null, null, groupId, pageRequest);
    }
}
