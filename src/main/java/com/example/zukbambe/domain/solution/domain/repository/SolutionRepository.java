package com.example.zukbambe.domain.solution.domain.repository;

import com.example.zukbambe.domain.solution.domain.Solution;
import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SolutionRepository extends JpaRepository<Solution, Long> {

    @Query("""
        select s
        from Solution s
        join fetch s.problem
        where s.solutionId = :solutionId
        """)
    Optional<Solution> findWithProblemBySolutionId(@Param("solutionId") Long solutionId);

    // 문제 제목은 LIKE 대신 locate로 찾아서 %, _도 글자 그대로 찾는다. 그룹은 지금 그 그룹에 속한 멤버의 제출만 고른다
    @Query(value = """
        select s
        from Solution s
        join fetch s.user u
        join fetch s.problem p
        where (:problemId is null or p.problemId = :problemId)
          and (:email is null or u.email = :email)
          and (:status is null or s.status = :status)
          and (:language is null or s.language = :language)
          and (cast(:start as LocalDateTime) is null or s.submittedAt >= :start)
          and (cast(:end as LocalDateTime) is null or s.submittedAt < :end)
          and (:problemTitle is null or locate(lower(cast(:problemTitle as String)), lower(p.title)) > 0)
          and (:groupId is null or u.userId in (select m.id.userId from GroupMember m where m.id.groupId = :groupId))
        """,
        countQuery = """
        select count(s)
        from Solution s
        join s.user u
        join s.problem p
        where (:problemId is null or p.problemId = :problemId)
          and (:email is null or u.email = :email)
          and (:status is null or s.status = :status)
          and (:language is null or s.language = :language)
          and (cast(:start as LocalDateTime) is null or s.submittedAt >= :start)
          and (cast(:end as LocalDateTime) is null or s.submittedAt < :end)
          and (:problemTitle is null or locate(lower(cast(:problemTitle as String)), lower(p.title)) > 0)
          and (:groupId is null or u.userId in (select m.id.userId from GroupMember m where m.id.groupId = :groupId))
        """)
    Page<Solution> findAllByFilter(
        @Param("problemId") Long problemId,
        @Param("email") String email,
        @Param("status") Status status,
        @Param("language") Language language,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end,
        @Param("problemTitle") String problemTitle,
        @Param("groupId") Long groupId,
        Pageable pageable
    );

    // 유저마다 따로 세지 않도록 주어진 유저들의 제출을 결과별로 한 번에 센다
    @Query("""
        select s.user.userId as userId, s.status as status, count(s) as submissionCount
        from Solution s
        where s.user.userId in :userIds
        group by s.user.userId, s.status
        """)
    List<UserStatusCountRow> countByUserIdsAndStatus(@Param("userIds") Collection<Long> userIds);

    // 학생 제출을 주(월요일 시작)와 결과별로 센다. submitted_at은 한국 시간으로 저장되므로 그대로 자른다.
    // groupId가 있으면 지금 그 그룹에 속한 학생의 제출만 센다
    @Query(
        value = """
            select cast(date_trunc('week', s.submitted_at) as date) as "weekStart",
                   s.status as "status",
                   count(*) as "submissionCount"
            from tbl_solutions s
            join tbl_users u on u.user_id = s.user_id
            where u.role = 'STUDENT'
              and (cast(:groupId as bigint) is null
                   or s.user_id in (select m.user_id from tbl_group_members m where m.group_id = cast(:groupId as bigint)))
            group by 1, 2
            """,
        nativeQuery = true
    )
    List<WeeklyStatusCountRow> countStudentSubmissionsByWeekAndStatus(@Param("groupId") Long groupId);

    @Query("select s.solutionId from Solution s where s.status = :status order by s.solutionId")
    List<Long> findIdsByStatus(@Param("status") Status status);

    @Query("""
        select s.language as language, s.status as status
        from Solution s
        where s.user.userId = :userId
          and s.submittedAt >= :start
          and s.submittedAt < :end
        """)
    List<SubmissionRow> findSubmissionsByUserIdAndPeriod(
        @Param("userId") Long userId,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end
    );

    @Query("""
        select distinct s.problem.problemId
        from Solution s
        where s.user.userId = :userId
          and s.problem.problemId in :problemIds
        """)
    Set<Long> findAttemptedProblemIds(
        @Param("userId") Long userId,
        @Param("problemIds") Collection<Long> problemIds
    );

    // 푼 사람이 처음 정답을 받기까지 낸 제출 한 번당 문제 ID 한 줄씩 가져온다. 순서는 시각 대신 solutionId로 비교한다
    @Query("""
        select s.problem.problemId
        from Solution s
        where s.problem.problemId in :problemIds
          and s.solutionId <= (
              select min(a.solutionId)
              from Solution a
              where a.problem = s.problem
                and a.user = s.user
                and a.status = com.example.zukbambe.domain.solution.domain.enums.Status.ACCEPTED
          )
        """)
    List<Long> findAttemptProblemIds(@Param("problemIds") Collection<Long> problemIds);
}
