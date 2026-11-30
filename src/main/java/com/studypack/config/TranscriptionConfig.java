package com.studypack.config;

import com.studypack.transcription.TranscriptionProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TranscriptionProperties.class)
public class TranscriptionConfig {
}
