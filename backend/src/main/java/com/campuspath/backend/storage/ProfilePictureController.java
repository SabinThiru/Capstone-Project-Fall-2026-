
package com.campuspath.backend.storage;

import org.springframework.http.MediaType;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/users/me/profile-picture")
public class ProfilePictureController {

    private final S3Service s3Service;

    public ProfilePictureController(S3Service s3Service) {
        this.s3Service = s3Service;
    }

    // Upload or replace profile picture
    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> uploadProfilePicture(
            @RequestParam("photo") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            return ResponseEntity.status(401).build();
        }

        try {
            s3Service.uploadProfilePicture(
                    file, jwt.getSubject());

            return ResponseEntity.ok(Map.of(
                    "message",
                    "Profile picture uploaded successfully"
            ));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage()));

        } catch (IOException | S3Exception e) {

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "Profile picture upload failed"));
        }
    }


    @GetMapping
    public ResponseEntity<?> getProfilePicture(
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            return ResponseEntity.status(401).build();
        }

        try {
            String userId = jwt.getSubject();

            // Check if the student has a profile picture
            if (!s3Service.profilePictureExists(userId)) {
                return ResponseEntity.noContent().build();
            }

            // Retrieve the picture from AWS S3
            var image = s3Service.retrieveProfilePicture(userId);

            return ResponseEntity.ok()
                    .contentType(MediaType.IMAGE_JPEG)
                    .cacheControl(CacheControl.noStore())
                    .body(image.asByteArray());

        } catch (S3Exception e) {

            if (e.statusCode() == 404) {
                return ResponseEntity.noContent().build();
            }

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "Profile picture retrieval failed"));
        }
    }




    // Delete profile picture
    @DeleteMapping
    public ResponseEntity<?> deleteProfilePicture(
            @AuthenticationPrincipal Jwt jwt) {

        if (jwt == null) {
            return ResponseEntity.status(401).build();
        }

        try {
            s3Service.deleteUserProfilePicture(
                    jwt.getSubject());

            return ResponseEntity.noContent().build();

        } catch (S3Exception e) {

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "Profile picture deletion failed"));
        }
    }
}


