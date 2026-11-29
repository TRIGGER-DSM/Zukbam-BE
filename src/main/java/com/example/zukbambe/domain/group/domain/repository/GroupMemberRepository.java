package com.example.zukbambe.domain.group.domain.repository;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.GroupMemberId;
import com.example.zukbambe.domain.user.domain.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    @EntityGraph(attributePaths = "user")
    List<GroupMember> findAllByGroupOrderByJoinedAtAsc(Group group);

    @EntityGraph(attributePaths = "group")
    List<GroupMember> findAllByUserOrderByJoinedAtDesc(User user);

    void deleteAllByGroup(Group group);

    @Query("""
        select m.id.groupId as groupId, count(m) as memberCount
        from GroupMember m
        where m.id.groupId in :groupIds
        group by m.id.groupId
        """)
    List<GroupMemberCountRow> countByGroupIds(@Param("groupIds") Collection<Long> groupIds);

    @Query("""
        select m
        from GroupMember m
        join fetch m.user
        where m.id.groupId in :groupIds
          and m.role = com.example.zukbambe.domain.group.domain.enums.GroupRole.OWNER
        """)
    List<GroupMember> findOwnersByGroupIds(@Param("groupIds") Collection<Long> groupIds);
}
