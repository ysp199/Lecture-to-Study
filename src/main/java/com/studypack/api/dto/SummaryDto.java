package com.studypack.api.dto;

import java.util.List;

public record SummaryDto(
        String tldr,
        List<SectionNote> sections,
        List<String> keyTakeaways
) {}
