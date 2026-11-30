package com.studypack.generation.schema;

import java.util.List;

public record GeneratedKeyTerms(
        List<GeneratedKeyTerm> terms
) {
    public record GeneratedKeyTerm(
            String term,
            String definition,
            long firstSeenTimestampSec,
            String importance
    ) {}
}
