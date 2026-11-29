package com.example.zukbambe.global.config;

import com.example.zukbambe.domain.group.domain.Group;
import com.example.zukbambe.domain.group.domain.enums.GroupType;
import com.example.zukbambe.domain.problem.domain.Problem;
import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.global.judge.JudgeProvider;
import com.example.zukbambe.global.security.jwt.JwtProvider;
import com.example.zukbambe.support.FixedClockConfig;
import com.example.zukbambe.support.TestFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static com.example.zukbambe.support.TestFixture.unique;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import({TestFixture.class, FixedClockConfig.class})
class TeacherConsoleAccessTest {

    @MockitoBean
    private JudgeProvider judgeProvider;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private TestFixture fixture;

    private String token;
    private User teacher;
    private User student;
    private Group group;

    @BeforeEach
    void setUp() {
        token = unique();
        teacher = fixture.teacher("teacher-" + token);
        student = fixture.student("student-" + token, 1, 1, 1);
        group = fixture.group("group-" + token, GroupType.STUDY, student);
    }

    @Test
    void 학생은_선생님_관리_API를_쓸_수_없다() throws Exception {
        mockMvc.perform(as(student, get("/students"))).andExpect(status().isForbidden());
        mockMvc.perform(as(student, get("/groups"))).andExpect(status().isForbidden());
        mockMvc.perform(as(student, get("/solutions/statistics"))).andExpect(status().isForbidden());
        mockMvc.perform(as(student, addMembers(group))).andExpect(status().isForbidden());
    }

    @Test
    void 로그인하지_않으면_선생님_관리_API를_쓸_수_없다() throws Exception {
        mockMvc.perform(get("/students")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/groups")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/solutions/statistics")).andExpect(status().isUnauthorized());
        mockMvc.perform(addMembers(group)).andExpect(status().isUnauthorized());
    }

    @Test
    void 선생님은_선생님_관리_API를_쓸_수_있다() throws Exception {
        mockMvc.perform(as(teacher, get("/students").param("groupId", group.getGroupId().toString())))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.students[0].userId").value(student.getUserId()))
            .andExpect(jsonPath("$.students[0].student.class").value(1));
        mockMvc.perform(as(teacher, get("/groups").param("type", "STUDY").param("keyword", token)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.groups[0].groupId").value(group.getGroupId()))
            .andExpect(jsonPath("$.groups[0].type").value("STUDY"));
        mockMvc.perform(as(teacher, get("/solutions/statistics").param("weeks", "4")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.weekly", hasSize(4)))
            .andExpect(jsonPath("$.weekly[3].weekStart").value("2026-11-23"));
        mockMvc.perform(as(teacher, addMembers(group))).andExpect(status().isNoContent());
    }

    @Test
    void 주_수는_1부터_52까지다() throws Exception {
        mockMvc.perform(as(teacher, get("/solutions/statistics").param("weeks", "0"))).andExpect(status().isBadRequest());
        mockMvc.perform(as(teacher, get("/solutions/statistics").param("weeks", "53"))).andExpect(status().isBadRequest());
    }

    @Test
    void 추가할_유저가_없으면_400이다() throws Exception {
        mockMvc.perform(as(teacher, post("/groups/{groupId}/members", group.getGroupId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"userIds\": []}")))
            .andExpect(status().isBadRequest());
    }

    @Test
    void 언어는_이름으로도_표시_이름으로도_좁힐_수_있다() throws Exception {
        Problem problem = fixture.problem(token + "-problem");
        fixture.solution(student, problem, Status.ACCEPTED, Language.CPP17, FixedClockConfig.NOW);
        fixture.solution(student, problem, Status.ACCEPTED, Language.PYTHON, FixedClockConfig.NOW);

        for (String language : new String[]{"CPP17", "C++17", "c++17"}) {
            mockMvc.perform(as(student, get("/solutions").param("problemTitle", token).param("language", language)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.solutions", hasSize(1)))
                .andExpect(jsonPath("$.solutions[0].language").value("C++17"))
                .andExpect(jsonPath("$.solutions[0].problemTitle").value(token + "-problem"))
                .andExpect(jsonPath("$.solutions[0].userName").value(student.getName()));
        }
        mockMvc.perform(as(student, get("/solutions").param("language", "Kotlin"))).andExpect(status().isBadRequest());
        mockMvc.perform(as(student, get("/solutions").param("status", "SOLVED"))).andExpect(status().isBadRequest());
        mockMvc.perform(as(student, get("/solutions").param("from", "2026/11/01"))).andExpect(status().isBadRequest());
    }

    private MockHttpServletRequestBuilder addMembers(Group target) {
        return post("/groups/{groupId}/members", target.getGroupId())
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"userIds\": [" + student.getUserId() + "]}");
    }

    private MockHttpServletRequestBuilder as(User user, MockHttpServletRequestBuilder request) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtProvider.generateAccessToken(user.getUserId(), user.getRole()));
    }
}
