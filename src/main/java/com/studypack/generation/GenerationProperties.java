package com.studypack.generation;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "studypack.generation")
public class GenerationProperties {
    private int maxRepairRetries = 2;
    private int quizBatchSize = 5;
    private int mapWindowMinutes = 5;
    private String modelName = "phi4-mini";
    private String promptVersion = "v1.0";
}
