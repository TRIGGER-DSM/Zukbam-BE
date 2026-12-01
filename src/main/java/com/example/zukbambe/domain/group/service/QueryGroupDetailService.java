package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupDetailResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupMemberResponse;
import com.example.zukbambe.domain.student.domain.Student;
import com.example.zukbambe.domain.student.domain.repository.StudentRepository;
import com.example.zukbambe.domain.user.domain.UserStats;
import com.example.zukbambe.domain.user.facade.UserFacade;
import com.example.zukbambe.domain.user.facade.UserStatsFacade;
import com.example.zukbambe.domain.user.presentation.dto.response.StudentInfoResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QueryGroupDetailService {

    private final UserFacade userFacade;
    private final UserStatsFacade userStatsFacade;
    private final GroupFacade groupFacade;
    private final GroupMemberRepository groupMemberRepository;
    private final StudentRepository studentRepository;

    @Transactional(readOnly = true)
    public GroupDetailResponse execute(Long groupId) {
        Group group = groupFacade.getGroupById(groupId);
        groupFacade.checkReadable(group, userFacade.getCurrentUser());

        List<GroupMember> members = groupMemberRepository.findAllByGroupOrderByJoinedAtAsc(group);
        List<Long> userIds = members.stream().map(member -> member.getUser().getUserId()).toList();

        // 멤버마다 따로 조회하지 않도록 학번과 풀이 기록을 한 번에 가져온다. 선생님은 학생 정보가 없다
        Map<Long, StudentInfoResponse> studentByUserId = studentRepository.findAllById(userIds).stream()
            .collect(Collectors.toMap(Student::getUserId, StudentInfoResponse::from));
        Map<Long, UserStats> statsByUserId = userStatsFacade.getStats(userIds);

        return GroupDetailResponse.of(group, members.stream()
            .map(member -> GroupMemberResponse.of(
                member,
                studentByUserId.get(member.getUser().getUserId()),
                statsByUserId.get(member.getUser().getUserId())
            ))
            .toList());
    }
}
