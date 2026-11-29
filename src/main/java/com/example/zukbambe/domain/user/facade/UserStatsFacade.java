package com.example.zukbambe.domain.user.facade;

import com.example.zukbambe.domain.solution.domain.SubmissionCounts;
import com.example.zukbambe.domain.solution.domain.repository.SolutionRepository;
import com.example.zukbambe.domain.solution.domain.repository.UserStatusCountRow;
import com.example.zukbambe.domain.solvedhistory.domain.repository.SolvedHistoryRepository;
import com.example.zukbambe.domain.solvedhistory.domain.repository.UserSolvedCountRow;
import com.example.zukbambe.domain.user.domain.UserStats;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class UserStatsFacade {

    private final SolvedHistoryRepository solvedHistoryRepository;
    private final SolutionRepository solutionRepository;

    public UserStats getStats(Long userId) {
        return getStats(List.of(userId)).get(userId);
    }

    // 유저마다 따로 세지 않도록 한 번에 센다. 활동이 없는 유저도 빠짐없이 0으로 들어 있다
    public Map<Long, UserStats> getStats(Collection<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, Long> solvedCounts = solvedHistoryRepository.countByUserIds(userIds).stream()
            .collect(Collectors.toMap(UserSolvedCountRow::getUserId, UserSolvedCountRow::getSolvedCount));

        Map<Long, SubmissionCounts> submissionCounts = new HashMap<>();
        for (UserStatusCountRow row : solutionRepository.countByUserIdsAndStatus(userIds)) {
            submissionCounts.merge(
                row.getUserId(),
                SubmissionCounts.of(row.getStatus(), row.getSubmissionCount()),
                SubmissionCounts::plus
            );
        }

        return userIds.stream().distinct().collect(Collectors.toMap(
            Function.identity(),
            userId -> new UserStats(
                solvedCounts.getOrDefault(userId, 0L),
                submissionCounts.getOrDefault(userId, SubmissionCounts.EMPTY)
            )
        ));
    }
}
