package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupInvitation;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.GroupMemberId;
import com.example.zukbambe.domain.group.domain.enums.GroupRole;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.domain.enums.InvitationStatus;
import com.example.zukbambe.domain.group.domain.repository.GroupInvitationRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupRepository;
import com.example.zukbambe.domain.group.exception.GroupNotFoundException;
import com.example.zukbambe.domain.group.exception.GroupOwnerCannotLeaveException;
import com.example.zukbambe.domain.group.exception.GroupTypeForbiddenException;
import com.example.zukbambe.domain.group.exception.NotGroupMemberException;
import com.example.zukbambe.domain.group.exception.NotGroupOwnerException;
import com.example.zukbambe.domain.group.presentation.dto.request.GroupRequest;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupDetailResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupMemberResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSummaryResponse;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.exception.UserNotFoundException;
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

import java.time.LocalDateTime;
import java.util.List;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class GroupTeacherManagementTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QueryGroupDetailService queryGroupDetailService;
    @Autowired
    private QueryMyGroupsService queryMyGroupsService;
    @Autowired
    private CreateGroupService createGroupService;
    @Autowired
    private UpdateGroupService updateGroupService;
    @Autowired
    private DeleteGroupService deleteGroupService;
    @Autowired
    private RemoveGroupMemberService removeGroupMemberService;
    @Autowired
    private AddGroupMembersService addGroupMembersService;
    @Autowired
    private GroupRepository groupRepository;
    @Autowired
    private GroupMemberRepository groupMemberRepository;
    @Autowired
    private GroupInvitationRepository groupInvitationRepository;
    @Autowired
    private TestFixture fixture;

    private String token;
    private User teacher;
    private User owner;
    private User member;
    private User outsider;
    private Group group;

    @BeforeEach
    void setUp() {
        token = unique();
        teacher = fixture.teacher("teacher-" + token);
        owner = fixture.student("owner-" + token, 1, 1, 1);
        member = fixture.student("member-" + token, 1, 1, 2);
        outsider = fixture.student("outsider-" + token, 1, 1, 3);
        group = fixture.group("study-" + token, GroupType.STUDY, owner, member);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void 선생님은_멤버가_아니어도_그룹_상세를_볼_수_있다() {
        fixture.login(teacher);

        GroupDetailResponse response = queryGroupDetailService.execute(group.getGroupId());

        assertThat(response.type()).isEqualTo(GroupType.STUDY);
        assertThat(response.members()).extracting(GroupMemberResponse::userId, GroupMemberResponse::role)
            .containsExactlyInAnyOrder(
                tuple(owner.getUserId(), GroupRole.OWNER),
                tuple(member.getUserId(), GroupRole.MEMBER)
            );
    }

    @Test
    void 멤버가_아닌_학생은_그룹_상세를_볼_수_없다() {
        fixture.login(outsider);

        assertThatThrownBy(() -> queryGroupDetailService.execute(group.getGroupId()))
            .isInstanceOf(NotGroupMemberException.class);
    }

    @Test
    void 그룹_멤버마다_이메일_학번_랭크_XP_풀이_기록이_나온다() {
        Problem problem = fixture.problem("problem-" + token);
        fixture.solved(member, problem);
        fixture.solution(member, problem, Status.WRONG_ANSWER, FixedClockConfig.NOW);
        fixture.solution(member, problem, Status.ACCEPTED, FixedClockConfig.NOW);
        fixture.setXp(member, 300);
        Group classGroup = fixture.group("class-" + token, GroupType.CLASS, teacher, member);
        fixture.login(member);

        GroupDetailResponse response = queryGroupDetailService.execute(classGroup.getGroupId());

        GroupMemberResponse student = memberOf(response, member);
        assertThat(student.name()).isEqualTo(member.getName());
        assertThat(student.email()).isEqualTo(member.getEmail());
        assertThat(student.student().grade()).isEqualTo((short) 1);
        assertThat(student.student().classNumber()).isEqualTo((short) 1);
        assertThat(student.student().number()).isEqualTo((short) 2);
        assertThat(student.rankName()).isEqualTo("대나무 3m");
        assertThat(student.xp()).isEqualTo(300L);
        assertThat(student.solvedCount()).isEqualTo(1);
        assertThat(student.submissionCount()).isEqualTo(2);
        assertThat(student.accuracy()).isEqualTo(50.0);

        // 선생님은 학생 정보가 없고, 제출이 없으면 정답률은 null이다
        GroupMemberResponse teacherMember = memberOf(response, teacher);
        assertThat(teacherMember.student()).isNull();
        assertThat(teacherMember.submissionCount()).isZero();
        assertThat(teacherMember.accuracy()).isNull();
    }

    @Test
    void 선생님은_그룹장이_아니어도_그룹을_수정하고_유형을_바꿀_수_있다() {
        fixture.login(teacher);

        updateGroupService.execute(group.getGroupId(), new GroupRequest("1학년 1반", "소개", GroupType.CLASS));

        Group updated = groupRepository.findById(group.getGroupId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("1학년 1반");
        assertThat(updated.getType()).isEqualTo(GroupType.CLASS);
    }

    @Test
    void 그룹장이_아닌_멤버는_그룹을_수정할_수_없다() {
        fixture.login(member);

        assertThatThrownBy(() -> updateGroupService.execute(group.getGroupId(), new GroupRequest("title", null, null)))
            .isInstanceOf(NotGroupOwnerException.class);
    }

    @Test
    void 유형을_생략하고_수정하면_유형은_그대로다() {
        fixture.login(teacher);
        Long classGroupId = createGroupService.execute(new GroupRequest("class-" + token, null, GroupType.CLASS));

        updateGroupService.execute(classGroupId, new GroupRequest("renamed-" + token, null, null));

        assertThat(groupRepository.findById(classGroupId).orElseThrow().getType()).isEqualTo(GroupType.CLASS);
    }

    @Test
    void 학생_그룹장은_유형을_바꿀_수_없지만_같은_유형은_그대로_보낼_수_있다() {
        fixture.login(owner);

        assertThatThrownBy(() -> updateGroupService.execute(group.getGroupId(), new GroupRequest("title", null, GroupType.CLASS)))
            .isInstanceOf(GroupTypeForbiddenException.class);

        updateGroupService.execute(group.getGroupId(), new GroupRequest("title", null, GroupType.STUDY));
        assertThat(groupRepository.findById(group.getGroupId()).orElseThrow().getTitle()).isEqualTo("title");
    }

    @Test
    void 학생은_스터디_그룹만_만들_수_있고_유형을_생략하면_스터디다() {
        fixture.login(outsider);

        Long groupId = createGroupService.execute(new GroupRequest("study-" + token, null, null));

        assertThat(groupRepository.findById(groupId).orElseThrow().getType()).isEqualTo(GroupType.STUDY);
        assertThatThrownBy(() -> createGroupService.execute(new GroupRequest("class-" + token, null, GroupType.CLASS)))
            .isInstanceOf(GroupTypeForbiddenException.class);
        assertThatThrownBy(() -> createGroupService.execute(new GroupRequest("school-" + token, null, GroupType.SCHOOL)))
            .isInstanceOf(GroupTypeForbiddenException.class);
    }

    @Test
    void 선생님은_반과_학교_그룹을_만들고_그룹장이_된다() {
        fixture.login(teacher);

        Long schoolId = createGroupService.execute(new GroupRequest("school-" + token, null, GroupType.SCHOOL));

        assertThat(groupRepository.findById(schoolId).orElseThrow().getType()).isEqualTo(GroupType.SCHOOL);
        assertThat(groupMemberRepository.findById(new GroupMemberId(teacher.getUserId(), schoolId)).orElseThrow().isOwner())
            .isTrue();
    }

    @Test
    void 선생님은_그룹장이_아니어도_그룹을_삭제할_수_있다() {
        fixture.invitation(group, owner, outsider, FixedClockConfig.NOW.plusDays(7));
        fixture.login(teacher);

        deleteGroupService.execute(group.getGroupId());

        assertThat(groupRepository.findById(group.getGroupId())).isEmpty();
        assertThat(groupMemberRepository.existsById(new GroupMemberId(member.getUserId(), group.getGroupId()))).isFalse();
    }

    @Test
    void 선생님은_멤버를_내보낼_수_있지만_그룹장은_내보낼_수_없다() {
        fixture.login(teacher);

        removeGroupMemberService.execute(group.getGroupId(), member.getUserId());

        assertThat(groupMemberRepository.existsById(new GroupMemberId(member.getUserId(), group.getGroupId()))).isFalse();
        assertThatThrownBy(() -> removeGroupMemberService.execute(group.getGroupId(), owner.getUserId()))
            .isInstanceOf(GroupOwnerCannotLeaveException.class);
    }

    @Test
    void 선생님은_초대_없이_학생을_바로_멤버로_넣는다() {
        User another = fixture.student("another-" + token, 1, 1, 4);
        GroupInvitation pending = fixture.invitation(group, owner, outsider, FixedClockConfig.NOW.plusDays(7));

        addGroupMembersService.execute(
            group.getGroupId(), List.of(outsider.getUserId(), another.getUserId(), member.getUserId(), outsider.getUserId())
        );

        GroupMember added = groupMemberRepository.findById(new GroupMemberId(outsider.getUserId(), group.getGroupId()))
            .orElseThrow();
        assertThat(added.getRole()).isEqualTo(GroupRole.MEMBER);
        assertThat(added.getJoinedAt()).isEqualTo(FixedClockConfig.NOW);
        assertThat(groupMemberRepository.existsById(new GroupMemberId(another.getUserId(), group.getGroupId()))).isTrue();
        // 이미 멤버였던 유저는 그대로이고, 바로 들어온 학생에게 남은 초대는 취소된다
        assertThat(groupMemberRepository.findById(new GroupMemberId(member.getUserId(), group.getGroupId())).orElseThrow()
            .getRole()).isEqualTo(GroupRole.MEMBER);
        assertThat(groupInvitationRepository.findById(pending.getInvitationId()).orElseThrow().getStatus())
            .isEqualTo(InvitationStatus.CANCELED);
    }

    @Test
    void 바로_넣은_학생은_내_그룹_목록에서_유형과_함께_보인다() {
        addGroupMembersService.execute(group.getGroupId(), List.of(outsider.getUserId()));
        fixture.login(outsider);

        assertThat(queryMyGroupsService.execute().groups())
            .extracting(GroupSummaryResponse::groupId, GroupSummaryResponse::type, GroupSummaryResponse::myRole)
            .containsExactly(tuple(group.getGroupId(), GroupType.STUDY, GroupRole.MEMBER));
    }

    @Test
    void 그룹장은_바로_넣어도_역할이_바뀌지_않는다() {
        addGroupMembersService.execute(group.getGroupId(), List.of(owner.getUserId()));

        assertThat(groupMemberRepository.findById(new GroupMemberId(owner.getUserId(), group.getGroupId())).orElseThrow()
            .isOwner()).isTrue();
    }

    @Test
    void 없는_유저가_섞여_있으면_아무도_넣지_않는다() {
        assertThatThrownBy(() -> addGroupMembersService.execute(
            group.getGroupId(), List.of(outsider.getUserId(), Long.MAX_VALUE)
        )).isInstanceOf(UserNotFoundException.class);

        assertThat(groupMemberRepository.existsById(new GroupMemberId(outsider.getUserId(), group.getGroupId()))).isFalse();
    }

    @Test
    void 없는_그룹에는_넣을_수_없다() {
        assertThatThrownBy(() -> addGroupMembersService.execute(Long.MAX_VALUE, List.of(outsider.getUserId())))
            .isInstanceOf(GroupNotFoundException.class);
    }

    private GroupMemberResponse memberOf(GroupDetailResponse response, User user) {
        return response.members().stream()
            .filter(row -> row.userId().equals(user.getUserId()))
            .findFirst()
            .orElseThrow();
    }
}
