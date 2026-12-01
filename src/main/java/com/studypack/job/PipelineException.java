package com.studypack.job;

import lombok.Getter;

@Getter
public class PipelineException extends RuntimeException {

    private final String stepName;
    private final String errorCode;

    public PipelineException(String stepName, String errorCode, String message) {
        super(message);
        this.stepName = stepName;
        this.errorCode = errorCode;
    }

    public PipelineException(String stepName, String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.stepName = stepName;
        this.errorCode = errorCode;
    }
}
