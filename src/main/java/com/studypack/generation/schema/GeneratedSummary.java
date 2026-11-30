package com.studypack.generation.schema;

import java.util.List;

public record GeneratedSummary(
        String tldr,
        List<SectionNote> sections,
        List<String> keyTakeaways
) {
    public record SectionNote(
            String heading,
            String content,
            long startTimestampSec,
            long endTimestampSec
    ) {}
}
