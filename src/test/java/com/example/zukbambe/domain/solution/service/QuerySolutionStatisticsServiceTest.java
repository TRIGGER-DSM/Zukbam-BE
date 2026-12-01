package com.example.zukbambe.domain.solution.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.exception.GroupNotFoundException;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionStatisticsResponse;
import com.example.zukbambe.domain.solution.presentation.dto.response.WeeklySolutionStatisticsResponse;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

// 오늘은 2026-11-25(수)이고 이번 주는 11-23(월)부터다. 다른 테스트의 제출도 같은 DB에 있어서 그룹으로 좁혀 확인한다
@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class QuerySolutionStatisticsServiceTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QuerySolutionStatisticsService querySolutionStatisticsService;
    @Autowired
    private TestFixture fixture;

    private User teacher;
    private User alice;
    private User bob;
    private User outsider;
    private Problem problem;
    private Group group;

    @BeforeEach
    void setUp() {
        String token = unique();
        teacher = fixture.teacher("teacher-" + token);
        alice = fixture.student("alice-" + token, 1, 1, 1);
        bob = fixture.student("bob-" + token, 1, 1, 2);
        outsider = fixture.student("outsider-" + token, 1, 1, 3);
        problem = fixture.problem("problem-" + token);
        // 선생님이 그룹장인 반이라도 선생님의 제출은 세지 않는다
        group = fixture.group("group-" + token, GroupType.CLASS, teacher, alice, bob);
    }

    @Test
    void 그룹_학생의_전체_제출_정답_오답_정답률을_센다() {
        fixture.solution(alice, problem, Status.ACCEPTED, at(2026, 11, 23, 0, 0, 0));
        fixture.solution(alice, problem, Status.WRONG_ANSWER, at(2026, 11, 22, 23, 59, 59));
        fixture.solution(alice, problem, Status.COMPILE_ERROR, at(2026, 11, 25, 9, 0, 0));
        fixture.solution(bob, problem, Status.TIME_LIMIT_EXCEEDED, at(2026, 11, 17, 12, 0, 0));
        fixture.solution(bob, problem, Status.INTERNAL_ERROR, at(2026, 11, 24, 12, 0, 0));
        fixture.solution(bob, problem, Status.RUNTIME_ERROR, at(2026, 11, 10, 12, 0, 0));
        // 그래프 기간보다 오래된 제출도 합계에는 들어간다
        fixture.solution(bob, problem, Status.ACCEPTED, at(2026, 10, 1, 12, 0, 0));
        fixture.solution(teacher, problem, Status.ACCEPTED, at(2026, 11, 24, 12, 0, 0));
        fixture.solution(outsider, problem, Status.ACCEPTED, at(2026, 11, 24, 12, 0, 0));

        SolutionStatisticsResponse response = querySolutionStatisticsService.execute(group.getGroupId(), 3);

        assertThat(response.totalCount()).isEqualTo(7);
        assertThat(response.acceptedCount()).isEqualTo(2);
        assertThat(response.wrongCount()).isEqualTo(4);
        assertThat(response.accuracy()).isEqualTo(33.3);
    }

    @Test
    void 주별_그래프는_월요일부터_일요일까지_묶어_오래된_주부터_내려준다() {
        fixture.solution(alice, problem, Status.ACCEPTED, at(2026, 11, 23, 0, 0, 0));
        fixture.solution(alice, problem, Status.WRONG_ANSWER, at(2026, 11, 22, 23, 59, 59));
        fixture.solution(alice, problem, Status.COMPILE_ERROR, at(2026, 11, 25, 9, 0, 0));
        fixture.solution(bob, problem, Status.TIME_LIMIT_EXCEEDED, at(2026, 11, 17, 12, 0, 0));
        fixture.solution(bob, problem, Status.INTERNAL_ERROR, at(2026, 11, 24, 12, 0, 0));
        fixture.solution(bob, problem, Status.RUNTIME_ERROR, at(2026, 11, 10, 12, 0, 0));

        SolutionStatisticsResponse response = querySolutionStatisticsService.execute(group.getGroupId(), 3);

        assertThat(response.weekly())
            .extracting(
                WeeklySolutionStatisticsResponse::weekStart,
                WeeklySolutionStatisticsResponse::weekEnd,
                WeeklySolutionStatisticsResponse::totalCount,
                WeeklySolutionStatisticsResponse::acceptedCount,
                WeeklySolutionStatisticsResponse::wrongCount,
                WeeklySolutionStatisticsResponse::accuracy
            )
            .containsExactly(
                tuple(LocalDate.of(2026, 11, 9), LocalDate.of(2026, 11, 15), 1L, 0L, 1L, 0.0),
                tuple(LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 22), 2L, 0L, 2L, 0.0),
                tuple(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29), 3L, 1L, 1L, 50.0)
            );
    }

    @Test
    void 제출이_없는_주도_0으로_채운다() {
        fixture.solution(alice, problem, Status.ACCEPTED, at(2026, 11, 24, 12, 0, 0));

        SolutionStatisticsResponse response = querySolutionStatisticsService.execute(group.getGroupId(), 5);

        assertThat(response.weekly()).hasSize(5);
        assertThat(response.weekly().getFirst().weekStart()).isEqualTo(LocalDate.of(2026, 10, 26));
        assertThat(response.weekly().subList(0, 4))
            .allSatisfy(week -> {
                assertThat(week.totalCount()).isZero();
                assertThat(week.accuracy()).isNull();
            });
        assertThat(response.weekly().getLast().totalCount()).isEqualTo(1);
    }

    @Test
    void 그룹을_주지_않으면_모든_학생의_제출을_세고_선생님의_제출은_세지_않는다() {
        long before = querySolutionStatisticsService.execute(null, 1).totalCount();

        fixture.solution(teacher, problem, Status.ACCEPTED, at(2026, 11, 24, 12, 0, 0));
        fixture.solution(outsider, problem, Status.WRONG_ANSWER, at(2026, 11, 24, 12, 0, 0));

        assertThat(querySolutionStatisticsService.execute(null, 1).totalCount()).isEqualTo(before + 1);
    }

    @Test
    void 없는_그룹이면_404다() {
        assertThatThrownBy(() -> querySolutionStatisticsService.execute(Long.MAX_VALUE, 8))
            .isInstanceOf(GroupNotFoundException.class);
    }

    private LocalDateTime at(int year, int month, int day, int hour, int minute, int second) {
        return LocalDateTime.of(year, month, day, hour, minute, second);
    }
}
