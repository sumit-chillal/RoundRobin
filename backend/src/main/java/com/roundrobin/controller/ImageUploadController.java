package com.roundrobin.controller;

import com.roundrobin.dto.ImageUploadResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/uploads")
@Tag(name = "Uploads", description = "Validated image uploads stored locally and served under /uploads/**")
public class ImageUploadController {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L; // 5MB
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/png", ".png",
            "image/jpeg", ".jpg",
            "image/webp", ".webp"
    );

    private final Path uploadsDir;

    public ImageUploadController(@Value("${app.uploads.dir:./uploads}") String uploadsDir) {
        this.uploadsDir = Paths.get(uploadsDir).toAbsolutePath().normalize();
    }

    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a PNG, JPEG, or WEBP image (max 5MB)")
    public ResponseEntity<ImageUploadResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Image file size exceeds the 5MB limit");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.containsKey(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Unsupported image format. Allowed formats: PNG, JPEG, WEBP");
        }
        String ext = ALLOWED_TYPES.get(contentType.toLowerCase());
        String storedName = UUID.randomUUID() + ext;

        try {
            Files.createDirectories(uploadsDir);
            Path destination = uploadsDir.resolve(storedName).normalize();
            if (!destination.startsWith(uploadsDir)) {
                throw new IllegalArgumentException("Invalid upload path");
            }
            file.transferTo(destination);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image", ex);
        }

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ImageUploadResponse(
                        storedName,
                        contentType.toLowerCase(),
                        file.getSize(),
                        "/uploads/" + storedName
                ));
    }
}
