package com.campuspath.backend.storage;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfilePictureController {

    private final S3Service s3Service;

    public ProfilePictureController(S3Service s3Service) {
        this.s3Service = s3Service;
    }

    @PostMapping("/picture")
    public ResponseEntity<?> uploadProfilePicture(
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Unauthorized"));
        }

        try {
            String userId = jwt.getSubject();

            String key = s3Service.uploadProfilePicture(
                    file, userId);

            return ResponseEntity.ok(Map.of(
                    "message", "Profile picture uploaded successfully",
                    "key", key
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Upload failed"));
        }
    }
}

