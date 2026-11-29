package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.repository.GroupInvitationRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.user.domain.repository.UserRepository;
import com.example.zukbambe.domain.user.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AddGroupMembersService {

    private final GroupFacade groupFacade;
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupInvitationRepository groupInvitationRepository;
    private final Clock clock;

    // 선생님이 학생을 초대 없이 바로 넣는다. 권한은 SecurityConfig에서 확인한다
    @Transactional
    public void execute(Long groupId, List<Long> userIds) {
        groupFacade.getGroupById(groupId);
        Set<Long> distinctUserIds = Set.copyOf(userIds);

        // 없는 유저가 섞여 있으면 아무도 넣지 않는다
        if (userRepository.countByUserIdIn(distinctUserIds) != distinctUserIds.size()) {
            throw new UserNotFoundException();
        }

        groupMemberRepository.insertMembersIfAbsent(groupId, distinctUserIds, LocalDateTime.now(clock));
        // 바로 들어온 유저에게 남은 이 그룹 초대는 더 이상 수락할 일이 없으므로 취소한다
        groupInvitationRepository.cancelPendingInvitations(groupId, distinctUserIds);
    }
}
