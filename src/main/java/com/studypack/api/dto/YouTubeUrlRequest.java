package com.studypack.api.dto;

import jakarta.validation.constraints.NotBlank;

public record YouTubeUrlRequest(
        @NotBlank String url
) {}
