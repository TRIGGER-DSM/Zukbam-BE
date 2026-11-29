package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.exception.GroupTypeForbiddenException;
import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.group.presentation.dto.request.GroupRequest;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.facade.UserFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UpdateGroupService {

    private final UserFacade userFacade;
    private final GroupFacade groupFacade;

    @Transactional
    public void execute(Long groupId, GroupRequest request) {
        User user = userFacade.getCurrentUser();
        Group group = groupFacade.getGroupById(groupId);
        groupFacade.getOwner(group, user.getUserId());

        // 유형을 보내지 않는 기존 화면에서 수정해도 유형이 바뀌지 않도록 생략하면 그대로 둔다
        GroupType type = request.type() != null ? request.type() : group.getType();
        if (type != group.getType() && !user.isTeacher()) {
            throw new GroupTypeForbiddenException();
        }

        group.update(request.title(), request.introduce(), type);
    }
}
