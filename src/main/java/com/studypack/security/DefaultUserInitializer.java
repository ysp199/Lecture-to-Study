package com.studypack.security;

import com.studypack.model.User;
import com.studypack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultUserInitializer implements ApplicationRunner {

    public static final String DEFAULT_EMAIL = "user@studypack.local";

    private final UserRepository userRepository;
    private volatile UUID defaultUserId;

    @Override
    public void run(ApplicationArguments args) {
        User user = userRepository.findByEmail(DEFAULT_EMAIL)
                .orElseGet(() -> {
                    User created = User.builder()
                            .email(DEFAULT_EMAIL)
                            .passwordHash("single-user-mode")
                            .displayName("Local Student")
                            .build();
                    return userRepository.save(created);
                });
        this.defaultUserId = user.getId();
        log.info("Default single-user account ready: id={}", defaultUserId);
    }

    public UUID getDefaultUserId() {
        if (defaultUserId == null) {
            User user = userRepository.findByEmail(DEFAULT_EMAIL)
                    .orElseThrow(() -> new IllegalStateException("Default user not initialized"));
            defaultUserId = user.getId();
        }
        return defaultUserId;
    }
}
