package com.example.zukbambe.domain.solution.service;

import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.solution.domain.SubmissionCounts;
import com.example.zukbambe.domain.solution.domain.enums.Status;
import com.example.zukbambe.domain.solution.domain.repository.SolutionRepository;
import com.example.zukbambe.domain.solution.domain.repository.WeeklyStatusCountRow;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionStatisticsResponse;
import com.example.zukbambe.domain.solution.presentation.dto.response.WeeklySolutionStatisticsResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class QuerySolutionStatisticsService {

    private final SolutionRepository solutionRepository;
    private final GroupFacade groupFacade;
    private final Clock clock;

    @Transactional(readOnly = true)
    public SolutionStatisticsResponse execute(Long groupId, int weeks) {
        if (groupId != null) {
            groupFacade.getGroupById(groupId);
        }

        // 전체 합계와 주별 그래프를 같은 집계에서 만든다. 주 단위로 묶여 있어서 한 해에 쉰 몇 줄 정도다
        SubmissionCounts total = SubmissionCounts.EMPTY;
        Map<LocalDate, SubmissionCounts> countsByWeek = new HashMap<>();
        for (WeeklyStatusCountRow row : solutionRepository.countStudentSubmissionsByWeekAndStatus(groupId)) {
            SubmissionCounts counts = SubmissionCounts.of(Status.valueOf(row.getStatus()), row.getSubmissionCount());
            total = total.plus(counts);
            countsByWeek.merge(row.getWeekStart(), counts, SubmissionCounts::plus);
        }

        // 이번 주를 포함해 최근 weeks주를 오래된 순서로, 제출이 없는 주도 0으로 채워 내려준다
        LocalDate thisWeek = LocalDate.now(clock).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<WeeklySolutionStatisticsResponse> weekly = IntStream.range(0, weeks)
            .mapToObj(i -> thisWeek.minusWeeks(weeks - 1 - i))
            .map(weekStart -> WeeklySolutionStatisticsResponse.of(
                weekStart, countsByWeek.getOrDefault(weekStart, SubmissionCounts.EMPTY)
            ))
            .toList();

        return SolutionStatisticsResponse.of(total, weekly);
    }
}
