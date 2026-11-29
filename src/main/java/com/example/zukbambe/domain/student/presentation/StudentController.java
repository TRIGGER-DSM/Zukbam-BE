package com.example.zukbambe.domain.student.presentation;

import com.example.zukbambe.domain.student.presentation.dto.response.StudentListResponse;
import com.example.zukbambe.domain.student.service.QueryStudentListService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Student")
@RestController
@RequestMapping("/students")
@RequiredArgsConstructor
public class StudentController {

    private final QueryStudentListService queryStudentListService;

    /**
     * 학생 목록 조회<p>
     * TEACHER 권한 필요. 학생 성취도 화면에 쓰는 전체 학생 목록으로, 학년·반·번호 순서로 나온다.
     * keyword를 생략하면 모든 학생이 나온다. 숫자 4자리(예: 1학년 2반 5번은 1205)면 학번이 같은 학생을,
     * 아니면 이름에 keyword가 들어간 학생을 찾는다. groupId를 주면 지금 그 그룹에 속한 학생만 나온다.
     * 학생마다 XP, 랭크, 푼 문제 수, 제출 수, 정답률, 현재 스트릭, 최장 스트릭을 함께 내려준다.
     * 정답률(accuracy)은 채점이 끝난 제출 중 정답의 비율(%)이고, 채점이 끝난 제출이 없으면 null이다.
     */
    @GetMapping
    public StudentListResponse getStudents(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long groupId,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return queryStudentListService.execute(keyword, groupId, page, size);
    }
}
