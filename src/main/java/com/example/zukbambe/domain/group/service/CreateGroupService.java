package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.enums.GroupRole;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupRepository;
import com.example.zukbambe.domain.group.exception.GroupTypeForbiddenException;
import com.example.zukbambe.domain.group.presentation.dto.request.GroupRequest;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.facade.UserFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CreateGroupService {

    private final UserFacade userFacade;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional
    public Long execute(GroupRequest request) {
        User user = userFacade.getCurrentUser();
        GroupType type = request.type() != null ? request.type() : GroupType.STUDY;
        // 반·학교 그룹은 학교에서 정한 단위라 선생님만 만들 수 있다
        if (type != GroupType.STUDY && !user.isTeacher()) {
            throw new GroupTypeForbiddenException();
        }

        Group group = groupRepository.save(Group.of(request.title(), request.introduce(), type));
        groupMemberRepository.save(GroupMember.of(user, group, GroupRole.OWNER));
        return group.getGroupId();
    }
}
