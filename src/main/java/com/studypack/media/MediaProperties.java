package com.studypack.media;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "studypack.media")
public class MediaProperties {
    private String ffmpegPath = "ffmpeg";
    private String ffprobePath = "ffprobe";
    private int chunkDurationSec = 600;
    private int chunkOverlapSec = 5;
}
