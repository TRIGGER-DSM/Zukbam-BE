package com.example.zukbambe.domain.solution.presentation;

import com.example.zukbambe.domain.solution.domain.enums.Language;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.solution.presentation.dto.request.RunSolutionRequest;
import com.example.zukbambe.domain.solution.presentation.dto.request.SubmitSolutionRequest;
import com.example.zukbambe.domain.solution.presentation.dto.response.RunSolutionResponse;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionListResponse;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionResponse;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionStatisticsResponse;
import com.example.zukbambe.domain.solution.service.QuerySolutionDetailService;
import com.example.zukbambe.domain.solution.service.QuerySolutionListService;
import com.example.zukbambe.domain.solution.service.QuerySolutionStatisticsService;
import com.example.zukbambe.domain.solution.service.RunSolutionService;
import com.example.zukbambe.domain.solution.service.SubmitSolutionService;
import com.example.zukbambe.domain.solution.service.dto.SolutionFilter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;

@Tag(name = "Solution")
@RestController
@RequestMapping("/solutions")
@RequiredArgsConstructor
public class SolutionController {

    private final SubmitSolutionService submitSolutionService;
    private final QuerySolutionListService querySolutionListService;
    private final QuerySolutionDetailService querySolutionDetailService;
    private final QuerySolutionStatisticsService querySolutionStatisticsService;
    private final RunSolutionService runSolutionService;

    /**
     * 풀이 제출<p>
     * 채점은 비동기로 진행되니 결과는 풀이 상세 조회로 확인한다. 1분에 10번까지 제출할 수 있다.
     * 생성된 풀이 경로는 Location 헤더로 반환한다.
     */
    @ApiResponse(responseCode = "201")
    @PostMapping("/{problemId}")
    public ResponseEntity<Void> submitSolution(
        @PathVariable Long problemId,
        @RequestBody @Valid SubmitSolutionRequest request
    ) {
        Long solutionId = submitSolutionService.execute(problemId, request);
        URI location = URI.create("/solutions/" + solutionId);
        return ResponseEntity.created(location).build();
    }

    /**
     * 풀이 실행<p>
     * 채점 전에 입력값을 직접 넣어 실행해 볼 수 있다. 문제의 시간·메모리 제한이 적용되고 결과는 저장하지 않는다.
     * 입력은 최대 5개이고 1분에 10번까지 실행할 수 있다. 결과는 inputs 순서대로 나온다.
     */
    @PostMapping("/{problemId}/run")
    public RunSolutionResponse runSolution(
        @PathVariable Long problemId,
        @RequestBody @Valid RunSolutionRequest request
    ) {
        return runSolutionService.execute(problemId, request);
    }

    /**
     * 풀이 목록 조회<p>
     * 최신순으로 나오고 page는 1부터 시작한다. 아래 조건을 함께 주면 모두 만족하는 풀이만 나온다.
     * problemId(문제), email(제출한 유저), status(채점 결과), language(언어, CPP17처럼 이름이나 C++17처럼 표시 이름),
     * from·to(제출한 날짜, yyyy-MM-dd이고 그날을 포함), problemTitle(문제 제목의 일부, 대소문자 구분 없음),
     * groupId(지금 그 그룹에 속한 멤버의 풀이). groupId는 그 그룹 멤버이거나 선생님일 때만 쓸 수 있다.
     * 다른 유저의 풀이는 선생님이거나 그 문제를 내가 푼 적이 있을 때만 code가 나오고, 아니면 null이다.
     */
    @GetMapping
    public SolutionListResponse getSolutions(
        @RequestParam(defaultValue = "1") @Min(1) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(required = false) Long problemId,
        @RequestParam(required = false) String email,
        @RequestParam(required = false) Status status,
        @RequestParam(required = false) Language language,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(required = false) String problemTitle,
        @RequestParam(required = false) Long groupId
    ) {
        return querySolutionListService.execute(page, size, SolutionFilter.builder()
            .problemId(problemId)
            .email(email)
            .status(status)
            .language(language)
            .from(from)
            .to(to)
            .problemTitle(problemTitle)
            .groupId(groupId)
            .build());
    }

    /**
     * 제출 통계 조회<p>
     * TEACHER 권한 필요. 대시보드에 쓰는 학생 제출 통계로, 선생님의 제출은 세지 않는다.
     * totalCount는 전체 제출 수, acceptedCount는 정답 수, wrongCount는 오답(틀렸습니다, 시간 초과, 런타임 에러, 컴파일 에러) 수이다.
     * 채점 중이거나 채점 서버 오류가 난 제출은 전체 제출 수에만 들어간다.
     * accuracy는 정답 / (정답 + 오답)을 백분율로 소수 첫째 자리까지 나타내고, 채점이 끝난 제출이 없으면 null이다.
     * 합계는 전체 기간 기준이고, weekly는 이번 주를 포함한 최근 weeks주(월요일 시작)를 오래된 순서로 내려준다. 제출이 없는 주도 0으로 나온다.
     * groupId를 주면 지금 그 그룹에 속한 학생의 제출만 센다.
     */
    @GetMapping("/statistics")
    public SolutionStatisticsResponse getSolutionStatistics(
        @RequestParam(required = false) Long groupId,
        @RequestParam(defaultValue = "8") @Min(1) @Max(52) int weeks
    ) {
        return querySolutionStatisticsService.execute(groupId, weeks);
    }

    /**
     * 풀이 상세 조회<p>
     * 다른 유저의 풀이는 선생님이거나 그 문제를 내가 푼 적이 있을 때만 code가 나오고, 아니면 null이다.
     * 채점이 아직 안 끝났으면 status가 PENDING이다.
     */
    @GetMapping("/{solutionId}")
    public SolutionResponse getSolution(@PathVariable Long solutionId) {
        return querySolutionDetailService.execute(solutionId);
    }
}
