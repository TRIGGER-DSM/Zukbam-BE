package com.example.zukbambe.domain.solution.service;

import com.example.zukbambe.domain.group.facade.GroupFacade;
import com.example.zukbambe.domain.problem.facade.ProblemFacade;
import com.example.zukbambe.domain.solution.domain.Solution;
import com.example.zukbambe.domain.solution.domain.repository.SolutionRepository;
import com.example.zukbambe.domain.solution.exception.InvalidSolutionPeriodException;
import com.example.zukbambe.domain.solution.presentation.dto.response.SolutionListResponse;
import com.example.zukbambe.domain.solution.service.dto.SolutionFilter;
import com.example.zukbambe.domain.solvedhistory.domain.repository.SolvedHistoryRepository;
import com.example.zukbambe.domain.user.domain.User;
import com.example.zukbambe.domain.user.facade.UserFacade;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuerySolutionListService {

    private final SolutionRepository solutionRepository;
    private final SolvedHistoryRepository solvedHistoryRepository;
    private final ProblemFacade problemFacade;
    private final GroupFacade groupFacade;
    private final UserFacade userFacade;

    @Transactional(readOnly = true)
    public SolutionListResponse execute(int page, int size, SolutionFilter filter) {
        if (filter.problemId() != null) {
            problemFacade.getProblemById(filter.problemId());
        }
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new InvalidSolutionPeriodException();
        }

        User currentUser = userFacade.getCurrentUser();
        // 멤버가 아닌 그룹으로 좁히면 그 그룹에 누가 있는지 드러나므로 그룹을 볼 수 있을 때만 허용한다
        if (filter.groupId() != null) {
            groupFacade.checkReadable(groupFacade.getGroupById(filter.groupId()), currentUser);
        }

        Long currentUserId = currentUser.getUserId();
        boolean isTeacher = currentUser.isTeacher();
        Page<Solution> solutions = solutionRepository.findAllByFilter(
            filter.problemId(),
            filter.email(),
            filter.status(),
            filter.language(),
            startOfDay(filter.from()),
            startOfDay(filter.to() == null ? null : filter.to().plusDays(1)),
            blankToNull(filter.problemTitle()),
            filter.groupId(),
            PageRequest.of(page - 1, size, Sort.by("submittedAt").descending())
        );
        Set<Long> solvedProblemIds = findSolvedProblemIds(currentUserId, solutions);

        // 선생님이거나, 내 풀이이거나, 그 풀이의 문제를 내가 푼 적이 있으면 코드를 볼 수 있다
        return SolutionListResponse.of(
            solutions,
            solution -> isTeacher
                || solution.getUser().getUserId().equals(currentUserId)
                || solvedProblemIds.contains(solution.getProblem().getProblemId())
        );
    }

    // submitted_at은 한국 시간으로 저장되므로 날짜의 0시를 그대로 경계로 쓴다
    private LocalDateTime startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Set<Long> findSolvedProblemIds(Long userId, Page<Solution> solutions) {
        Set<Long> problemIds = solutions.getContent().stream()
            .map(solution -> solution.getProblem().getProblemId())
            .collect(Collectors.toSet());
        if (problemIds.isEmpty()) {
            return Set.of();
        }
        return solvedHistoryRepository.findSolvedProblemIds(userId, problemIds);
    }
}
