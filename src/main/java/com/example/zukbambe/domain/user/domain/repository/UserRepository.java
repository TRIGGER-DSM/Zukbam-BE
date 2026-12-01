package com.example.zukbambe.domain.user.domain.repository;

import com.example.zukbambe.domain.user.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByUserIdIn(Collection<Long> userIds);

    // 읽고 더해서 저장하면 동시 지급 때 한쪽이 사라진다. 한 문장으로 더하고 랭크도 같은 값으로 다시 고른다
    @Modifying
    @Query(
        value = """
            update tbl_users
            set xp = tbl_users.xp + :amount,
                user_rank_id = (
                    select r.user_rank_id from tbl_user_ranks r
                    where r.xp <= tbl_users.xp + :amount
                    order by r.xp desc limit 1
                )
            where user_id = :userId
            """,
        nativeQuery = true
    )
    int addXp(@Param("userId") Long userId, @Param("amount") long amount);

    @Modifying
    @Query(
        value = """
            update tbl_users
            set xp = tbl_users.xp + :amount,
                user_rank_id = (
                    select r.user_rank_id from tbl_user_ranks r
                    where r.xp <= tbl_users.xp + :amount
                    order by r.xp desc limit 1
                )
            where user_id in (select sh.user_id from tbl_solved_histories sh where sh.problem_id = :problemId)
            """,
        nativeQuery = true
    )
    int addXpToProblemSolvers(@Param("problemId") Long problemId, @Param("amount") long amount);

    // 그 랭크 문제를 푼 개수만큼 차액을 곱해서 더한다
    @Modifying
    @Query(
        value = """
            update tbl_users u
            set xp = u.xp + :amount * c.solved_count,
                user_rank_id = (
                    select r.user_rank_id from tbl_user_ranks r
                    where r.xp <= u.xp + :amount * c.solved_count
                    order by r.xp desc limit 1
                )
            from (
                select sh.user_id, count(*) as solved_count
                from tbl_solved_histories sh
                join tbl_problems p on p.problem_id = sh.problem_id
                where p.problem_rank_id = :problemRankId
                group by sh.user_id
            ) c
            where c.user_id = u.user_id
            """,
        nativeQuery = true
    )
    int addXpToProblemRankSolvers(@Param("problemRankId") Long problemRankId, @Param("amount") long amount);

    // 내역 합계를 기준값으로 보고 XP와 랭크를 다시 맞춘다. 랭크 기준이 DB에서 바뀌었을 때도 여기서 반영된다
    @Modifying
    @Query(
        value = """
            update tbl_users u
            set xp = t.total,
                user_rank_id = (
                    select r.user_rank_id from tbl_user_ranks r
                    where r.xp <= t.total
                    order by r.xp desc limit 1
                )
            from (
                select coalesce(sum(h.amount), 0) as total
                from tbl_xp_histories h
                where h.user_id = :userId
            ) t
            where u.user_id = :userId
            """,
        nativeQuery = true
    )
    int recalculateXp(@Param("userId") Long userId);

    // 이름의 일부로 찾는다. 대소문자는 구분하지 않고 나 자신은 뺀다
    @EntityGraph(attributePaths = "rank")
    @Query("""
        select u
        from User u
        where u.userId <> :myUserId
          and locate(lower(:name), lower(u.name)) > 0
        order by u.name, u.userId
        """)
    Page<User> searchByName(@Param("myUserId") Long myUserId, @Param("name") String name, Pageable pageable);

    // 학년, 반, 번호가 모두 같은 학생을 찾는다. 나 자신은 뺀다
    @EntityGraph(attributePaths = "rank")
    @Query("""
        select u
        from User u
        where u.userId <> :myUserId
          and exists (
              select 1
              from Student s
              where s.user = u
                and s.grade = :grade
                and s.classNumber = :classNumber
                and s.studentNumber = :studentNumber
          )
        order by u.name, u.userId
        """)
    Page<User> searchByStudentCode(
        @Param("myUserId") Long myUserId,
        @Param("grade") short grade,
        @Param("classNumber") short classNumber,
        @Param("studentNumber") short studentNumber,
        Pageable pageable
    );
}
