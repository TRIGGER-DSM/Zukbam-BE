package com.example.zukbambe.domain.group.presentation;

import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.presentation.dto.request.AddGroupMembersRequest;
import com.example.zukbambe.domain.group.presentation.dto.request.GroupOwnerTransferRequest;
import com.example.zukbambe.domain.group.presentation.dto.request.GroupRequest;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupDetailResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupListResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSearchListResponse;
import com.example.zukbambe.domain.group.service.AddGroupMembersService;
import com.example.zukbambe.domain.group.service.CreateGroupService;
import com.example.zukbambe.domain.group.service.DeleteGroupService;
import com.example.zukbambe.domain.group.service.LeaveGroupService;
import com.example.zukbambe.domain.group.service.QueryGroupDetailService;
import com.example.zukbambe.domain.group.service.QueryGroupListService;
import com.example.zukbambe.domain.group.service.QueryMyGroupsService;
import com.example.zukbambe.domain.group.service.RemoveGroupMemberService;
import com.example.zukbambe.domain.group.service.TransferGroupOwnerService;
import com.example.zukbambe.domain.group.service.UpdateGroupService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@Tag(name = "Group")
@RestController
@RequestMapping("/groups")
@RequiredArgsConstructor
public class GroupController {

    private final CreateGroupService createGroupService;
    private final QueryGroupListService queryGroupListService;
    private final QueryMyGroupsService queryMyGroupsService;
    private final QueryGroupDetailService queryGroupDetailService;
    private final UpdateGroupService updateGroupService;
    private final DeleteGroupService deleteGroupService;
    private final AddGroupMembersService addGroupMembersService;
    private final LeaveGroupService leaveGroupService;
    private final RemoveGroupMemberService removeGroupMemberService;
    private final TransferGroupOwnerService transferGroupOwnerService;

    /**
     * 그룹 생성<p>
     * 만든 사람이 그룹장이 된다. type은 CLASS(반), STUDY(스터디), SCHOOL(학교) 중 하나이고 생략하면 STUDY다.
     * 반·학교 그룹은 선생님만 만들 수 있다. 생성된 그룹 경로는 Location 헤더로 반환한다.
     */
    @ApiResponse(responseCode = "201")
    @PostMapping
    public ResponseEntity<Void> createGroup(@RequestBody @Valid GroupRequest request) {
        Long groupId = createGroupService.execute(request);
        return ResponseEntity.created(URI.create("/groups/" + groupId)).build();
    }

    /**
     * 전체 그룹 목록 조회<p>
     * TEACHER 권한 필요. 내가 속하지 않은 그룹까지 모든 그룹을 최근에 만든 순서로 보여준다.
     * type으로 그룹 유형을, keyword로 그룹 이름의 일부(대소문자 구분 없음)를 골라 볼 수 있다.
     * 그룹마다 멤버 수와 그룹장을 함께 내려준다.
     */
    @GetMapping
    public GroupSearchListResponse getGroups(
        @RequestParam(required = false) GroupType type,
        @RequestParam(required = false) String keyword,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return queryGroupListService.execute(type, keyword, page, size);
    }

    /**
     * 내 그룹 목록 조회<p>
     * 내가 가입한 그룹을 최근에 가입한 순서로 보여준다.
     */
    @GetMapping("/me")
    public GroupListResponse getMyGroups() {
        return queryMyGroupsService.execute();
    }

    /**
     * 그룹 상세 조회<p>
     * 그룹 멤버와 선생님만 볼 수 있다. 멤버 목록은 가입한 순서대로 나온다.
     * 멤버마다 이메일, 학번(선생님은 null), 랭크, XP, 푼 문제 수, 제출 수, 정답률을 함께 내려준다.
     * 정답률(accuracy)은 채점이 끝난 제출 중 정답의 비율(%)이고, 채점이 끝난 제출이 없으면 null이다.
     */
    @GetMapping("/{groupId}")
    public GroupDetailResponse getGroup(@PathVariable Long groupId) {
        return queryGroupDetailService.execute(groupId);
    }

    /**
     * 그룹 수정<p>
     * 그룹장과 선생님만 수정할 수 있다. type을 생략하면 유형은 그대로 두고, 유형을 바꾸는 것은 선생님만 할 수 있다.
     */
    @PutMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateGroup(@PathVariable Long groupId, @RequestBody @Valid GroupRequest request) {
        updateGroupService.execute(groupId, request);
    }

    /**
     * 그룹 삭제<p>
     * 그룹장과 선생님만 삭제할 수 있다. 그룹의 멤버와 초대도 같이 지워진다.
     */
    @DeleteMapping("/{groupId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable Long groupId) {
        deleteGroupService.execute(groupId);
    }

    /**
     * 그룹 멤버 바로 추가<p>
     * TEACHER 권한 필요. 초대와 달리 학생이 수락하지 않아도 바로 일반 멤버가 된다. 선생님이 그 그룹 멤버가 아니어도 된다.
     * 이미 멤버인 유저는 건너뛰고, 추가된 유저에게 대기 중이던 이 그룹 초대는 취소된다.
     * 한 번에 500명까지 넣을 수 있고, 없는 유저가 섞여 있으면 아무도 추가되지 않는다.
     */
    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addGroupMembers(@PathVariable Long groupId, @RequestBody @Valid AddGroupMembersRequest request) {
        addGroupMembersService.execute(groupId, request.userIds());
    }

    /**
     * 그룹장 위임<p>
     * 그룹장만 할 수 있고, 같은 그룹 멤버에게만 넘길 수 있다.
     * 넘겨준 그룹장은 일반 멤버가 된다.
     */
    @PatchMapping("/{groupId}/owner")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transferGroupOwner(@PathVariable Long groupId, @RequestBody @Valid GroupOwnerTransferRequest request) {
        transferGroupOwnerService.execute(groupId, request.newOwnerId());
    }

    /**
     * 그룹 탈퇴<p>
     * 그룹장은 탈퇴할 수 없다. 다른 멤버에게 그룹장을 위임한 뒤 탈퇴하거나 그룹을 삭제해야 한다.
     */
    @DeleteMapping("/{groupId}/members/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveGroup(@PathVariable Long groupId) {
        leaveGroupService.execute(groupId);
    }

    /**
     * 그룹 멤버 내보내기<p>
     * 그룹장과 선생님만 할 수 있다. 그룹장은 내보낼 수 없다.
     */
    @DeleteMapping("/{groupId}/members/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeGroupMember(@PathVariable Long groupId, @PathVariable Long userId) {
        removeGroupMemberService.execute(groupId, userId);
    }
}
