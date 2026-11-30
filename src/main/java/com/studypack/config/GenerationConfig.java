package com.studypack.config;

import com.studypack.generation.GenerationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(GenerationProperties.class)
public class GenerationConfig {
}
