package com.studypack.transcription;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "studypack.transcription")
public class TranscriptionProperties {
    private int maxRetries = 3;
    private long retryDelayMs = 2000;
}
