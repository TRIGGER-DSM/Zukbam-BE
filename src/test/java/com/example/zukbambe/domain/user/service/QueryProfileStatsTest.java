package com.example.zukbambe.domain.user.service;

import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.presentation.dto.response.UserProfileResponse;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class QueryProfileStatsTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QueryUserProfileService queryUserProfileService;
    @Autowired
    private QueryMyProfileService queryMyProfileService;
    @Autowired
    private TestFixture fixture;

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 프로필에_제출_수와_정답률이_나온다() {
        User student = fixture.student("student-" + unique(), 1, 1, 1);
        Problem problem = fixture.problem("problem-" + unique());
        fixture.solved(student, problem);
        fixture.solution(student, problem, Status.ACCEPTED, FixedClockConfig.NOW);
        fixture.solution(student, problem, Status.ACCEPTED, FixedClockConfig.NOW);
        fixture.solution(student, problem, Status.RUNTIME_ERROR, FixedClockConfig.NOW);
        fixture.solution(student, problem, Status.INTERNAL_ERROR, FixedClockConfig.NOW);

        UserProfileResponse profile = queryUserProfileService.execute(student.getUserId());

        assertThat(profile.solvedCount()).isEqualTo(1);
        assertThat(profile.submissionCount()).isEqualTo(4);
        assertThat(profile.accuracy()).isEqualTo(66.7);
    }

    @Test
    void 내_프로필에도_같은_값이_나온다() {
        User student = fixture.student("student-" + unique(), 1, 1, 1);
        Problem problem = fixture.problem("problem-" + unique());
        fixture.solution(student, problem, Status.WRONG_ANSWER, FixedClockConfig.NOW);
        fixture.login(student);

        UserProfileResponse profile = queryMyProfileService.execute();

        assertThat(profile).isEqualTo(queryUserProfileService.execute(student.getUserId()));
        assertThat(profile.submissionCount()).isEqualTo(1);
        assertThat(profile.accuracy()).isEqualTo(0.0);
    }

    @Test
    void 채점이_끝난_제출이_없으면_정답률은_null이다() {
        User teacher = fixture.teacher("teacher-" + unique());

        UserProfileResponse profile = queryUserProfileService.execute(teacher.getUserId());

        assertThat(profile.submissionCount()).isZero();
        assertThat(profile.accuracy()).isNull();
    }
}
