package com.studypack.media;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "studypack.storage")
public class StorageProperties {
    private String baseDir = "./data/uploads";
}
