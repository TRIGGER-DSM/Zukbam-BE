package com.example.zukbambe.domain.student.domain.repository;

import com.example.zukbambe.domain.student.domain.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StudentRepository extends JpaRepository<Student, Long> {

    // 조건이 null이면 걸지 않는다. 이름은 대소문자 없이 일부로 찾고, 학번은 학년·반·번호가 모두 같아야 한다
    @Query(
        value = """
            select s
            from Student s
            join fetch s.user u
            join fetch u.rank
            where (:name is null or locate(lower(cast(:name as String)), lower(u.name)) > 0)
              and (:grade is null or (s.grade = :grade and s.classNumber = :classNumber and s.studentNumber = :studentNumber))
              and (:groupId is null or s.userId in (select m.id.userId from GroupMember m where m.id.groupId = :groupId))
            order by s.grade, s.classNumber, s.studentNumber, s.userId
            """,
        countQuery = """
            select count(s)
            from Student s
            join s.user u
            where (:name is null or locate(lower(cast(:name as String)), lower(u.name)) > 0)
              and (:grade is null or (s.grade = :grade and s.classNumber = :classNumber and s.studentNumber = :studentNumber))
              and (:groupId is null or s.userId in (select m.id.userId from GroupMember m where m.id.groupId = :groupId))
            """
    )
    Page<Student> search(
        @Param("name") String name,
        @Param("grade") Short grade,
        @Param("classNumber") Short classNumber,
        @Param("studentNumber") Short studentNumber,
        @Param("groupId") Long groupId,
        Pageable pageable
    );
}
