package com.example.zukbambe.support;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupInvitation;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.enums.GroupRole;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.domain.repository.GroupInvitationRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupRepository;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.problem.domain.repository.ProblemRepository;
import com.example.zukbambe.domain.rank.domain.repository.ProblemRankRepository;
import com.example.zukbambe.domain.rank.domain.repository.UserRankRepository;
import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.student.domain.Student;
import com.example.zukbambe.domain.student.domain.repository.StudentRepository;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.domain.enums.Role;
import com.example.zukbambe.domain.user.domain.repository.UserRepository;
import com.example.zukbambe.global.security.auth.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

// 여러 테스트가 같은 DB를 쓰므로 이름·이메일·제목에 매번 다른 값을 붙여 만든다
@TestComponent
@RequiredArgsConstructor
public class TestFixture {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final UserRankRepository userRankRepository;
    private final ProblemRepository problemRepository;
    private final ProblemRankRepository problemRankRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupInvitationRepository groupInvitationRepository;
    private final JdbcTemplate jdbcTemplate;

    public static String unique() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public User student(String name, int grade, int classNumber, int number) {
        User user = user(name, Role.STUDENT);
        studentRepository.save(Student.builder()
            .user(user)
            .grade((short) grade)
            .classNumber((short) classNumber)
            .studentNumber((short) number)
            .build());
        return user;
    }

    public User teacher(String name) {
        return user(name, Role.TEACHER);
    }

    // XP에 맞는 랭크도 같이 바꾼다
    public void setXp(User user, long xp) {
        jdbcTemplate.update("""
                update tbl_users
                set xp = ?,
                    user_rank_id = (select r.user_rank_id from tbl_user_ranks r where r.xp <= ? order by r.xp desc limit 1)
                where user_id = ?
                """,
            xp, xp, user.getUserId());
    }

    public Problem problem(String title) {
        return problemRepository.save(Problem.builder()
            .title(title)
            .content("content")
            .timeLimit(1.5)
            .memoryLimit(131072L)
            .rank(problemRankRepository.findByName("이슬").orElseThrow())
            .build());
    }

    public Long solution(User user, Problem problem, Status status, Language language, LocalDateTime submittedAt) {
        return jdbcTemplate.queryForObject("""
                insert into tbl_solutions (code, language, status, problem_id, user_id, submitted_at)
                values ('code', ?, ?, ?, ?, ?)
                returning solution_id
                """,
            Long.class, language.name(), status.name(), problem.getProblemId(), user.getUserId(), submittedAt);
    }

    public Long solution(User user, Problem problem, Status status, LocalDateTime submittedAt) {
        return solution(user, problem, status, Language.PYTHON, submittedAt);
    }

    public void solved(User user, Problem problem) {
        jdbcTemplate.update("insert into tbl_solved_histories (user_id, problem_id, solved_time) values (?, ?, ?)",
            user.getUserId(), problem.getProblemId(), LocalDateTime.of(2026, 11, 1, 12, 0));
    }

    public void streak(User user, int current, int max, LocalDate lastSolvedDate) {
        jdbcTemplate.update(
            "insert into tbl_streaks (user_id, current_streak, max_streak, last_solved_date) values (?, ?, ?, ?)",
            user.getUserId(), current, max, lastSolvedDate);
    }

    public Group group(String title, GroupType type, User owner, User... members) {
        Group group = groupRepository.save(Group.of(title, "introduce", type));
        groupMemberRepository.save(GroupMember.of(owner, group, GroupRole.OWNER));
        for (User member : members) {
            groupMemberRepository.save(GroupMember.of(member, group, GroupRole.MEMBER));
        }
        return group;
    }

    public GroupInvitation invitation(Group group, User inviter, User invitee, LocalDateTime expiresAt) {
        return groupInvitationRepository.save(GroupInvitation.of(group, inviter, invitee, expiresAt));
    }

    public void login(User user) {
        SecurityContextHolder.getContext().setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
            new CustomUserDetails(user.getUserId(), user.getRole()), null, java.util.List.of()
        ));
    }

    private User user(String name, Role role) {
        return userRepository.save(User.builder()
            .email(unique() + "-" + unique() + "@dsm.hs.kr")
            .password("password")
            .name(name)
            .role(role)
            .rank(userRankRepository.findByName("죽순").orElseThrow())
            .build());
    }
}
