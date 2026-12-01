package com.studypack.job;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "studypack.job")
public class JobProperties {
    private long pollIntervalMs = 5000;
    private long heartbeatIntervalMs = 30000;
    private long heartbeatTimeoutMs = 120000;
    private int maxConcurrent = 1;
}
