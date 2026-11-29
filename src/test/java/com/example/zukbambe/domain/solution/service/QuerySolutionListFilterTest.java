package com.example.zukbambe.domain.solution.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.exception.GroupNotFoundException;
import com.example.zukbambe.domain.group.exception.NotGroupMemberException;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.solution.exception.InvalidSolutionPeriodException;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionResponse;
import com.example.zukbambe.domain.solution.service.dto.SolutionFilter;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 다른 테스트의 풀이도 같은 DB에 있으므로 문제 제목에 붙인 토큰이나 그룹으로 이 테스트의 풀이만 골라 본다
@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class QuerySolutionListFilterTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QuerySolutionListService querySolutionListService;
    @Autowired
    private TestFixture fixture;

    private String token;
    private User teacher;
    private User owner;
    private User member;
    private User outsider;
    private Group group;
    private Long ownerAccepted;
    private Long ownerWrong;
    private Long memberCompileError;
    private Long outsiderAccepted;

    @BeforeEach
    void setUp() {
        token = unique();
        teacher = fixture.teacher("teacher-" + token);
        owner = fixture.student("owner-" + token, 1, 1, 1);
        member = fixture.student("member-" + token, 1, 1, 2);
        outsider = fixture.student("outsider-" + token, 1, 1, 3);
        group = fixture.group("group-" + token, GroupType.STUDY, owner, member);

        Problem sum = fixture.problem(token + "-Alpha%Sum");
        Problem beta = fixture.problem(token + "-beta");
        ownerAccepted = fixture.solution(owner, sum, Status.ACCEPTED, Language.PYTHON, LocalDateTime.of(2026, 11, 20, 10, 0));
        ownerWrong = fixture.solution(owner, beta, Status.WRONG_ANSWER, Language.CPP17, LocalDateTime.of(2026, 11, 21, 0, 0));
        memberCompileError = fixture.solution(member, sum, Status.COMPILE_ERROR, Language.JAVA, LocalDateTime.of(2026, 11, 21, 23, 59, 59));
        outsiderAccepted = fixture.solution(outsider, beta, Status.ACCEPTED, Language.CPP17, LocalDateTime.of(2026, 11, 22, 0, 0));

        fixture.login(teacher);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 문제_제목의_일부로_대소문자_없이_찾고_퍼센트는_글자_그대로_찾는다() {
        assertThat(ids(filter().problemTitle("  " + token + "-ALPHA%s "))).containsExactly(memberCompileError, ownerAccepted);
        assertThat(ids(filter().problemTitle(token + "-alpha_sum"))).isEmpty();
    }

    @Test
    void 채점_결과로_좁힌다() {
        assertThat(ids(filter().problemTitle(token).status(Status.ACCEPTED))).containsExactly(outsiderAccepted, ownerAccepted);
    }

    @Test
    void 언어로_좁힌다() {
        assertThat(ids(filter().problemTitle(token).language(Language.CPP17))).containsExactly(outsiderAccepted, ownerWrong);
    }

    @Test
    void 기간은_시작일과_종료일을_모두_포함한다() {
        LocalDate day = LocalDate.of(2026, 11, 21);

        assertThat(ids(filter().problemTitle(token).from(day).to(day))).containsExactly(memberCompileError, ownerWrong);
        assertThat(ids(filter().problemTitle(token).from(day))).containsExactly(outsiderAccepted, memberCompileError, ownerWrong);
        assertThat(ids(filter().problemTitle(token).to(day))).containsExactly(memberCompileError, ownerWrong, ownerAccepted);
    }

    @Test
    void 시작일이_종료일보다_늦으면_400이다() {
        SolutionFilter filter = filter().from(LocalDate.of(2026, 11, 22)).to(LocalDate.of(2026, 11, 21)).build();

        assertThatThrownBy(() -> querySolutionListService.execute(1, 20, filter))
            .isInstanceOf(InvalidSolutionPeriodException.class);
    }

    @Test
    void 그룹으로_좁히면_그_그룹_멤버의_풀이만_나온다() {
        assertThat(ids(filter().groupId(group.getGroupId()))).containsExactly(memberCompileError, ownerWrong, ownerAccepted);
    }

    @Test
    void 조건을_함께_주면_모두_만족하는_풀이만_나온다() {
        SolutionFilter.SolutionFilterBuilder filter = filter()
            .groupId(group.getGroupId())
            .problemTitle(token + "-alpha")
            .status(Status.ACCEPTED)
            .language(Language.PYTHON)
            .from(LocalDate.of(2026, 11, 20))
            .to(LocalDate.of(2026, 11, 20));

        assertThat(ids(filter)).containsExactly(ownerAccepted);
    }

    @Test
    void 그룹_멤버인_학생은_그룹으로_좁혀_볼_수_있다() {
        fixture.login(member);

        assertThat(ids(filter().groupId(group.getGroupId()))).hasSize(3);
    }

    @Test
    void 멤버가_아닌_학생은_그룹으로_좁혀_볼_수_없다() {
        fixture.login(outsider);

        assertThatThrownBy(() -> querySolutionListService.execute(1, 20, filter().groupId(group.getGroupId()).build()))
            .isInstanceOf(NotGroupMemberException.class);
    }

    @Test
    void 없는_그룹이면_404다() {
        assertThatThrownBy(() -> querySolutionListService.execute(1, 20, filter().groupId(Long.MAX_VALUE).build()))
            .isInstanceOf(GroupNotFoundException.class);
    }

    @Test
    void 풀이에_문제_제목과_제출한_유저가_나온다() {
        SolutionResponse response = querySolutionListService.execute(1, 20, filter().problemTitle(token + "-beta").email(owner.getEmail()).build())
            .solutions().getFirst();

        assertThat(response.solutionId()).isEqualTo(ownerWrong);
        assertThat(response.problemTitle()).isEqualTo(token + "-beta");
        assertThat(response.userId()).isEqualTo(owner.getUserId());
        assertThat(response.userName()).isEqualTo(owner.getName());
        assertThat(response.language()).isEqualTo(Language.CPP17);
        assertThat(response.status()).isEqualTo(Status.WRONG_ANSWER);
    }

    private SolutionFilter.SolutionFilterBuilder filter() {
        return SolutionFilter.builder();
    }

    // 최신순으로 나온다
    private List<Long> ids(SolutionFilter.SolutionFilterBuilder filter) {
        return querySolutionListService.execute(1, 100, filter.build()).solutions().stream()
            .map(SolutionResponse::solutionId)
            .toList();
    }
}
