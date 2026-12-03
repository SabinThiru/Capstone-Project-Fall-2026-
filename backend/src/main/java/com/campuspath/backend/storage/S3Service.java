

package com.campuspath.backend.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;

@Service
public class S3Service {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${AWS_S3_BUCKET_NAME:campuspath-profile-pictures-dev}")
    private String bucketName;

    public S3Service(S3Client s3Client,
                     S3Presigner s3Presigner) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
    }

    // Generate a consistent key for each student
    public String getProfilePictureKey(String userId) {
        return "profiles/" + userId + "/profile.jpg";
    }
    // Check whether a student has a profile picture
    public boolean profilePictureExists(String userId) {

        String key = getProfilePictureKey(userId);

        ListObjectsV2Request request =
                ListObjectsV2Request.builder()
                        .bucket(bucketName)
                        .prefix(key)
                        .build();

        return s3Client.listObjectsV2(request)
                .contents()
                .stream()
                .anyMatch(object -> object.key().equals(key));
    }

    // Upload or replace profile picture
    public String uploadProfilePicture(
            MultipartFile file, String userId)
            throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException(
                    "File is empty");
        }

        if (file.getSize() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Maximum file size is 5 MB");
        }

        String contentType = file.getContentType();

        if (!"image/jpeg".equals(contentType)
                && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Only JPG and PNG images are allowed");
        }

        BufferedImage image;

        try (var input = file.getInputStream()) {
            image = ImageIO.read(input);
        }

        if (image == null) {
            throw new IllegalArgumentException(
                    "Invalid image file");
        }

        // Convert the image to JPEG
        BufferedImage jpegImage = new BufferedImage(
                image.getWidth(),
                image.getHeight(),
                BufferedImage.TYPE_INT_RGB
        );

        var graphics = jpegImage.createGraphics();

        try {
            graphics.setColor(java.awt.Color.WHITE);
            graphics.fillRect(
                    0, 0,
                    image.getWidth(),
                    image.getHeight()
            );
            graphics.drawImage(image, 0, 0, null);
        } finally {
            graphics.dispose();
        }

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        ImageIO.write(jpegImage, "jpg", output);

        String key = getProfilePictureKey(userId);

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType("image/jpeg")
                .cacheControl("no-store")
                .build();

        s3Client.putObject(
                request,
                RequestBody.fromBytes(output.toByteArray())
        );

        return key;
    }

    // Retrieve image directly from S3
    public ResponseBytes<GetObjectResponse>
    retrieveProfilePicture(String userId) {

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(getProfilePictureKey(userId))
                .build();

        return s3Client.getObjectAsBytes(request);
    }

    // Generate a temporary signed URL
    public String generatePresignedUrl(String key) {

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(15))
                        .getObjectRequest(request)
                        .build();

        return s3Presigner
                .presignGetObject(presignRequest)
                .url()
                .toString();
    }

    // Delete an image using its S3 key
    public void deleteProfilePicture(String key) {

        DeleteObjectRequest request =
                DeleteObjectRequest.builder()
                        .bucket(bucketName)
                        .key(key)
                        .build();

        s3Client.deleteObject(request);
    }

    // Delete a student's profile picture
    public void deleteUserProfilePicture(String userId) {
        deleteProfilePicture(getProfilePictureKey(userId));
    }
}



