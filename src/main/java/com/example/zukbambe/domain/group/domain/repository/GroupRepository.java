package com.example.zukbambe.domain.group.domain.repository;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, Long> {

    // 조건이 null이면 걸지 않는다. 이름은 LIKE 대신 locate로 찾아서 %, _도 글자 그대로 찾는다
    @Query("""
        select g
        from Group g
        where (:type is null or g.type = :type)
          and (:keyword is null or locate(lower(cast(:keyword as String)), lower(g.title)) > 0)
        """)
    Page<Group> search(@Param("type") GroupType type, @Param("keyword") String keyword, Pageable pageable);
}
