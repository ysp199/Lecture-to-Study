package com.studypack.media;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final StorageProperties storageProperties;

    public String store(UUID userId, String filename, InputStream data) throws IOException {
        String sanitized = sanitizeFilename(filename);
        String storageKey = userId.toString() + "/" + UUID.randomUUID() + "_" + sanitized;
        Path target = resolvePath(storageKey);
        Files.createDirectories(target.getParent());
        Files.copy(data, target, StandardCopyOption.REPLACE_EXISTING);
        log.debug("Stored file at key={}", storageKey);
        return storageKey;
    }

    public String storeFile(UUID userId, String filename, Path sourceFile) throws IOException {
        try (InputStream in = Files.newInputStream(sourceFile)) {
            return store(userId, filename, in);
        }
    }

    public Path load(String storageKey) {
        Path path = resolvePath(storageKey);
        if (!Files.exists(path)) {
            throw new IllegalArgumentException("File not found for storage key: " + storageKey);
        }
        return path;
    }

    public void delete(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            return;
        }
        try {
            Path path = resolvePath(storageKey);
            Files.deleteIfExists(path);
            log.debug("Deleted file at key={}", storageKey);
        } catch (IOException e) {
            log.warn("Failed to delete file for key={}: {}", storageKey, e.getMessage());
        }
    }

    private Path resolvePath(String storageKey) {
        Path base = Path.of(storageProperties.getBaseDir()).toAbsolutePath().normalize();
        Path resolved = base.resolve(storageKey).normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("Invalid storage key: path traversal detected");
        }
        return resolved;
    }

    private String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "upload.bin";
        }
        return filename.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
