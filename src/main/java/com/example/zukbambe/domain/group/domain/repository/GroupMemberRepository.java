package com.example.zukbambe.domain.group.domain.repository;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.GroupMember;
import com.example.zukbambe.domain.group.domain.GroupMemberId;
import com.example.zukbambe.domain.user.domain.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    // 멤버 목록에 랭크 이름도 나가므로 함께 가져온다
    @EntityGraph(attributePaths = {"user", "user.rank"})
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

    // 이미 멤버인 유저는 건너뛴다. 초대를 동시에 수락해도 PK 충돌 없이 한 번만 들어간다
    @Modifying
    @Query(
        value = """
            insert into tbl_group_members (group_id, user_id, joined_at, role)
            select cast(:groupId as bigint), u.user_id, cast(:joinedAt as timestamp), 'MEMBER'
            from tbl_users u
            where u.user_id in (:userIds)
            on conflict (group_id, user_id) do nothing
            """,
        nativeQuery = true
    )
    int insertMembersIfAbsent(
        @Param("groupId") Long groupId,
        @Param("userIds") Collection<Long> userIds,
        @Param("joinedAt") LocalDateTime joinedAt
    );
}
