package com.studypack.config;

import com.studypack.media.MediaProperties;
import com.studypack.media.StorageProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties({StorageProperties.class, MediaProperties.class})
public class StorageConfig {

    private final StorageProperties storageProperties;

    @PostConstruct
    public void initStorageDir() throws IOException {
        Path base = Path.of(storageProperties.getBaseDir()).toAbsolutePath().normalize();
        Files.createDirectories(base);
        log.info("Initialized local storage directory at {}", base);
    }
}
