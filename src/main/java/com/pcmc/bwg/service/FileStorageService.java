package com.pcmc.bwg.service;

import com.pcmc.bwg.config.FileStorageProperties;
import com.pcmc.bwg.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    // Whitelisted so a crafted filename (e.g. "x.html" or "x.svg") can never be
    // stored and then served back from the same origin as a static resource -
    // that would let an uploaded "photo" execute as a stored-XSS payload.
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".pdf");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "application/pdf"
    );

    private final FileStorageProperties fileStorageProperties;

    public FileStorageService(FileStorageProperties fileStorageProperties) {
        this.fileStorageProperties = fileStorageProperties;
    }

    public String store(MultipartFile file) {
        log.info("START store");
        if (file == null || file.isEmpty()) {
            log.info("SUCCESS store (no file provided)");
            return null;
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dotIdx = original.lastIndexOf('.');
        String extension = dotIdx >= 0 ? original.substring(dotIdx).toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            log.warn("ERROR store rejected, unsupported extension: {}", extension);
            throw new BadRequestException("Unsupported file type. Allowed extensions: " + ALLOWED_EXTENSIONS);
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()
                && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            log.warn("ERROR store rejected, unsupported content type: {}", contentType);
            throw new BadRequestException("Unsupported file content type: " + contentType);
        }
        String storedName = UUID.randomUUID() + extension;

        try {
            Path uploadDir = Path.of(fileStorageProperties.getUploadDir()).toAbsolutePath();
            Files.createDirectories(uploadDir);
            Path target = uploadDir.resolve(storedName);
            file.transferTo(target);
        } catch (IOException e) {
            log.error("ERROR store storedName={} - {}", storedName, e.getMessage(), e);
            throw new BadRequestException("Failed to store uploaded photo: " + e.getMessage());
        }

        log.debug("Stored uploaded photo as: {}", storedName);
        log.info("SUCCESS store storedName={}", storedName);

        return fileStorageProperties.getBaseUrl() + "/" + storedName;
    }
}
