package com.studypack.api.dto;

import java.util.List;
import java.util.UUID;

public record TranscriptResponse(
        UUID lectureId,
        List<SegmentDto> segments
) {}
