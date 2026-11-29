package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberCountRow;
import com.example.zukbambe.domain.group.domain.repository.GroupMemberRepository;
import com.example.zukbambe.domain.group.domain.repository.GroupRepository;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSearchListResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSearchResponse;
import com.example.zukbambe.domain.user.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QueryGroupListService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional(readOnly = true)
    public GroupSearchListResponse execute(GroupType type, String keyword, int page, int size) {
        String trimmed = keyword == null || keyword.isBlank() ? null : keyword.trim();
        Page<Group> groups = groupRepository.search(
            type, trimmed, PageRequest.of(page, size, Sort.by("groupId").descending())
        );
        List<Long> groupIds = groups.getContent().stream().map(Group::getGroupId).toList();
        if (groupIds.isEmpty()) {
            return GroupSearchListResponse.of(groups, List.of());
        }

        // 그룹마다 따로 세지 않도록 이 페이지 그룹들의 멤버 수와 그룹장을 한 번에 가져온다
        Map<Long, Long> memberCountByGroupId = groupMemberRepository.countByGroupIds(groupIds).stream()
            .collect(Collectors.toMap(GroupMemberCountRow::getGroupId, GroupMemberCountRow::getMemberCount));
        Map<Long, User> ownerByGroupId = groupMemberRepository.findOwnersByGroupIds(groupIds).stream()
            .collect(Collectors.toMap(member -> member.getId().getGroupId(), GroupMember::getUser));

        return GroupSearchListResponse.of(groups, groups.getContent().stream()
            .map(group -> GroupSearchResponse.of(
                group,
                memberCountByGroupId.getOrDefault(group.getGroupId(), 0L),
                ownerByGroupId.get(group.getGroupId())
            ))
            .toList());
    }
}
