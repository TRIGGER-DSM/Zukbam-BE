package com.example.zukbambe.domain.solution.exception;

import com.example.zukbambe.global.error.exception.ZukBamException;

public class InvalidSolutionPeriodException extends ZukBamException {
    public InvalidSolutionPeriodException() {
        super(SolutionErrorCode.INVALID_PERIOD);
    }
}
