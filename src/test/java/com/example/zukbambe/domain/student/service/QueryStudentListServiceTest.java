package com.example.zukbambe.domain.student.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.exception.GroupNotFoundException;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.student.presentation.dto.response.StudentListResponse;
import com.example.zukbambe.domain.student.presentation.dto.response.StudentSummaryResponse;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 오늘은 2026-11-25다. 다른 테스트의 학생도 같은 DB에 있어서 그룹이나 이름에 붙인 토큰으로 좁혀 확인한다
@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class QueryStudentListServiceTest {

    private static final LocalDateTime SUBMITTED_AT = LocalDateTime.of(2026, 11, 24, 12, 0);

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QueryStudentListService queryStudentListService;
    @Autowired
    private TestFixture fixture;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String token;
    private User teacher;
    private User secondGrade;
    private User lastNumber;
    private User firstNumber;
    private User outsider;
    private Group group;

    @BeforeEach
    void setUp() {
        token = unique();
        teacher = fixture.teacher("teacher-" + token);
        secondGrade = fixture.student("가-" + token, 2, 1, 3);
        lastNumber = fixture.student("나-" + token, 1, 4, 20);
        firstNumber = fixture.student("다-" + token, 1, 4, 2);
        outsider = fixture.student("라-" + token, 1, 1, 1);
        group = fixture.group("group-" + token, GroupType.CLASS, teacher, secondGrade, lastNumber, firstNumber);
    }

    @Test
    void 그룹으로_좁히면_그_그룹의_학생만_학년_반_번호_순서로_나오고_선생님은_빠진다() {
        StudentListResponse response = queryStudentListService.execute(null, group.getGroupId(), 0, 20);

        assertThat(response.students()).extracting(StudentSummaryResponse::userId)
            .containsExactly(firstNumber.getUserId(), lastNumber.getUserId(), secondGrade.getUserId());
        assertThat(response.totalElements()).isEqualTo(3);
    }

    @Test
    void 학생마다_풀이_기록과_스트릭을_함께_내려준다() {
        Problem first = fixture.problem("problem-" + unique());
        Problem second = fixture.problem("problem-" + unique());
        fixture.solved(secondGrade, first);
        fixture.solved(secondGrade, second);
        fixture.solution(secondGrade, first, Status.ACCEPTED, SUBMITTED_AT);
        fixture.solution(secondGrade, second, Status.ACCEPTED, SUBMITTED_AT);
        fixture.solution(secondGrade, second, Status.WRONG_ANSWER, SUBMITTED_AT);
        fixture.solution(secondGrade, second, Status.INTERNAL_ERROR, SUBMITTED_AT);
        fixture.setXp(secondGrade, 120);
        // 어제 푼 스트릭은 이어지고, 그보다 오래되면 현재 스트릭은 0이지만 최장 스트릭은 남는다
        fixture.streak(secondGrade, 3, 5, LocalDate.of(2026, 11, 24));
        fixture.streak(firstNumber, 4, 4, LocalDate.of(2026, 11, 20));

        StudentListResponse response = queryStudentListService.execute(null, group.getGroupId(), 0, 20);

        StudentSummaryResponse active = rowOf(response, secondGrade);
        assertThat(active.name()).isEqualTo(secondGrade.getName());
        assertThat(active.email()).isEqualTo(secondGrade.getEmail());
        assertThat(active.student().grade()).isEqualTo((short) 2);
        assertThat(active.student().classNumber()).isEqualTo((short) 1);
        assertThat(active.student().number()).isEqualTo((short) 3);
        assertThat(active.xp()).isEqualTo(120L);
        assertThat(active.rankName()).isEqualTo("대나무 1m");
        assertThat(active.solvedCount()).isEqualTo(2);
        assertThat(active.submissionCount()).isEqualTo(4);
        assertThat(active.accuracy()).isEqualTo(66.7);
        assertThat(active.currentStreak()).isEqualTo(3);
        assertThat(active.maxStreak()).isEqualTo(5);

        StudentSummaryResponse broken = rowOf(response, firstNumber);
        assertThat(broken.currentStreak()).isZero();
        assertThat(broken.maxStreak()).isEqualTo(4);
    }

    @Test
    void 활동이_없는_학생은_0이고_정답률은_null이다() {
        StudentSummaryResponse idle = rowOf(queryStudentListService.execute(null, group.getGroupId(), 0, 20), lastNumber);

        assertThat(idle.solvedCount()).isZero();
        assertThat(idle.submissionCount()).isZero();
        assertThat(idle.accuracy()).isNull();
        assertThat(idle.currentStreak()).isZero();
        assertThat(idle.maxStreak()).isZero();
        assertThat(idle.rankName()).isEqualTo("죽순");
    }

    @Test
    void 이름의_일부로_찾으면_선생님은_빠진다() {
        StudentListResponse response = queryStudentListService.execute("  " + token.toUpperCase() + " ", null, 0, 20);

        assertThat(response.students()).extracting(StudentSummaryResponse::userId)
            .containsExactly(outsider.getUserId(), firstNumber.getUserId(), lastNumber.getUserId(), secondGrade.getUserId());
    }

    @Test
    void 숫자_4자리는_학번으로_찾는다() {
        StudentListResponse response = queryStudentListService.execute("1402", group.getGroupId(), 0, 20);

        assertThat(response.students()).extracting(StudentSummaryResponse::userId)
            .containsExactly(firstNumber.getUserId());
    }

    @Test
    void 조건이_없으면_모든_학생이_나온다() {
        // 이 테스트만 돌려도 setUp에서 만든 학생 4명으로 페이지가 차도록 그보다 적게 요청한다
        StudentListResponse response = queryStudentListService.execute(null, null, 0, 3);

        assertThat(response.students()).hasSize(3);
        assertThat(response.totalElements())
            .isEqualTo(jdbcTemplate.queryForObject("select count(*) from tbl_students", Long.class));
    }

    @Test
    void 없는_그룹이면_404다() {
        assertThatThrownBy(() -> queryStudentListService.execute(null, Long.MAX_VALUE, 0, 20))
            .isInstanceOf(GroupNotFoundException.class);
    }

    private StudentSummaryResponse rowOf(StudentListResponse response, User user) {
        return response.students().stream()
            .filter(row -> row.userId().equals(user.getUserId()))
            .findFirst()
            .orElseThrow();
    }
}
