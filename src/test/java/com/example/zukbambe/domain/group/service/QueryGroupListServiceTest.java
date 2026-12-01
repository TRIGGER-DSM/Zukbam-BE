package com.example.zukbambe.domain.group.service;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSearchListResponse;
import com.example.zukbambe.domain.group.presentation.dto.response.GroupSearchResponse;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

// 다른 테스트의 그룹도 같은 DB에 있으므로 이름에 붙인 토큰으로 이 테스트의 그룹만 골라 본다
@SpringBootTest
@Import({TestFixture.class, FixedClockConfig.class})
class QueryGroupListServiceTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private QueryGroupListService queryGroupListService;
    @Autowired
    private TestFixture fixture;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String token;
    private User teacher;
    private User student;
    private Group study;
    private Group classGroup;
    private Group school;

    @BeforeEach
    void setUp() {
        token = unique();
        teacher = fixture.teacher("teacher-" + token);
        student = fixture.student("student-" + token, 1, 1, 1);
        User another = fixture.student("another-" + token, 1, 1, 2);
        study = fixture.group(token + "-알고리즘 스터디", GroupType.STUDY, student, another);
        classGroup = fixture.group(token + "-1학년 1반", GroupType.CLASS, teacher, student, another);
        school = fixture.group(token + "-대덕SW%", GroupType.SCHOOL, teacher);
    }

    @Test
    void 멤버가_아닌_그룹까지_최근에_만든_순서로_멤버_수와_그룹장을_함께_내려준다() {
        GroupSearchListResponse response = queryGroupListService.execute(null, token, 0, 20);

        assertThat(response.groups())
            .extracting(
                GroupSearchResponse::groupId,
                GroupSearchResponse::type,
                GroupSearchResponse::memberCount,
                GroupSearchResponse::ownerId,
                GroupSearchResponse::ownerName
            )
            .containsExactly(
                tuple(school.getGroupId(), GroupType.SCHOOL, 1L, teacher.getUserId(), teacher.getName()),
                tuple(classGroup.getGroupId(), GroupType.CLASS, 3L, teacher.getUserId(), teacher.getName()),
                tuple(study.getGroupId(), GroupType.STUDY, 2L, student.getUserId(), student.getName())
            );
        assertThat(response.totalElements()).isEqualTo(3);
    }

    @Test
    void 유형으로_좁힌다() {
        assertThat(queryGroupListService.execute(GroupType.CLASS, token, 0, 20).groups())
            .extracting(GroupSearchResponse::groupId)
            .containsExactly(classGroup.getGroupId());
    }

    @Test
    void 이름은_대소문자_없이_일부로_찾고_퍼센트는_글자_그대로_찾는다() {
        assertThat(queryGroupListService.execute(null, " " + token.toUpperCase() + "-대덕sw% ", 0, 20).groups())
            .extracting(GroupSearchResponse::groupId)
            .containsExactly(school.getGroupId());
        assertThat(queryGroupListService.execute(null, token + "-대덕sw_", 0, 20).groups()).isEmpty();
    }

    @Test
    void 조건이_없으면_모든_그룹이_나온다() {
        GroupSearchListResponse response = queryGroupListService.execute(null, "  ", 0, 2);

        assertThat(response.groups()).hasSize(2);
        assertThat(response.totalElements())
            .isEqualTo(jdbcTemplate.queryForObject("select count(*) from tbl_groups", Long.class));
    }
}
