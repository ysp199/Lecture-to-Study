package com.studypack.security;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final DefaultUserInitializer defaultUserInitializer;

    public UUID getCurrentUserId() {
        return defaultUserInitializer.getDefaultUserId();
    }
}
