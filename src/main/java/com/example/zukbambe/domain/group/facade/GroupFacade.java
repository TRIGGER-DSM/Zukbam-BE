package com.example.zukbambe.domain.group.facade;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.GroupMemberId;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupRepository;
import com.example.zukbambe.domain.group.exception.GroupNotFoundException;
import com.example.zukbambe.domain.group.exception.NotGroupMemberException;
import com.example.zukbambe.domain.group.exception.NotGroupOwnerException;
import com.example.zukbambe.domain.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GroupFacade {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public Group getGroupById(Long groupId) {
        return groupRepository.findById(groupId)
            .orElseThrow(GroupNotFoundException::new);
    }

    public GroupMember getMember(Group group, Long userId) {
        return groupMemberRepository.findById(new GroupMemberId(userId, group.getGroupId()))
            .orElseThrow(NotGroupMemberException::new);
    }

    public GroupMember getOwner(Group group, Long userId) {
        GroupMember member = getMember(group, userId);
        if (!member.isOwner()) {
            throw new NotGroupOwnerException();
        }
        return member;
    }

    public boolean isMember(Group group, Long userId) {
        return groupMemberRepository.existsById(new GroupMemberId(userId, group.getGroupId()));
    }

    // 그룹 안의 정보는 멤버가 볼 수 있고, 선생님은 멤버가 아니어도 모든 그룹을 볼 수 있다
    public void checkReadable(Group group, User user) {
        if (!user.isTeacher()) {
            getMember(group, user.getUserId());
        }
    }

    // 그룹 수정, 삭제, 멤버 내보내기는 그룹장이 할 수 있고, 선생님은 그룹장이 아니어도 할 수 있다
    public void checkManageable(Group group, User user) {
        if (!user.isTeacher()) {
            getOwner(group, user.getUserId());
        }
    }
}
