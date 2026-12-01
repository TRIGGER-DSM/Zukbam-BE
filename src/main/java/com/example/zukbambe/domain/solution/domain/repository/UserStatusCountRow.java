package com.example.zukbambe.domain.solution.domain.repository;

import com.example.zukbambe.domain.solution.domain.enums.Status;

public interface UserStatusCountRow {
    Long getUserId();

    Status getStatus();

    Long getSubmissionCount();
}
