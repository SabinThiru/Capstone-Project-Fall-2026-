
package com.campuspath.backend.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class S3ServiceTest {

    @EnabledIfEnvironmentVariable(
            named = "RUN_AWS_TESTS",
            matches = "true"
    )
    @Test
    void testUploadRetrieveAndDelete() throws Exception {

        String bucketName = System.getenv("AWS_S3_BUCKET_NAME");
        String region = System.getenv("AWS_REGION");

        assertNotNull(bucketName, "Missing AWS_S3_BUCKET_NAME");
        assertNotNull(region, "Missing AWS_REGION");

        try (
                S3Client s3Client = S3Client.builder()
                        .region(Region.of(region))
                        .credentialsProvider(
                                DefaultCredentialsProvider.create())
                        .build();

                S3Presigner presigner = S3Presigner.builder()
                        .region(Region.of(region))
                        .credentialsProvider(
                                DefaultCredentialsProvider.create())
                        .build()
        ) {

            S3Service service = new S3Service(
                    s3Client, presigner);

            ReflectionTestUtils.setField(
                    service, "bucketName", bucketName);

            String userId = "test-" + UUID.randomUUID();

            try {

                // TEST 1: Check missing profile picture
                assertFalse(service.profilePictureExists(userId));

                System.out.println("MISSING PICTURE TEST PASSED");

                // TEST 2: Upload profile picture
                MockMultipartFile firstImage =
                        createTestImage(Color.RED);

                String key = service.uploadProfilePicture(
                        firstImage, userId);

                assertEquals(
                        "profiles/" + userId + "/profile.jpg",
                        key
                );

                assertTrue(service.profilePictureExists(userId));

                System.out.println("UPLOAD SUCCESS: " + key);

                // TEST 3: Retrieve profile picture
                var retrieved =
                        service.retrieveProfilePicture(userId);

                byte[] firstImageBytes = retrieved.asByteArray();

                assertEquals(
                        "image/jpeg",
                        retrieved.response().contentType()
                );

                BufferedImage decodedImage = ImageIO.read(
                        new ByteArrayInputStream(firstImageBytes));

                assertNotNull(decodedImage);
                assertEquals(100, decodedImage.getWidth());
                assertEquals(100, decodedImage.getHeight());

                System.out.println("RETRIEVAL SUCCESS");

                // TEST 4: Replace profile picture
                MockMultipartFile secondImage =
                        createTestImage(Color.BLUE);

                String replacementKey =
                        service.uploadProfilePicture(
                                secondImage, userId);

                assertEquals(key, replacementKey);

                byte[] replacementBytes =
                        service.retrieveProfilePicture(userId)
                                .asByteArray();

                assertFalse(java.util.Arrays.equals(
                        firstImageBytes, replacementBytes));

                System.out.println("REPLACEMENT SUCCESS");

                // TEST 5: Delete profile picture
                service.deleteUserProfilePicture(userId);

                System.out.println("DELETION SUCCESS");

                // TEST 6: Verify deletion
                assertFalse(service.profilePictureExists(userId));

                System.out.println("DELETION VERIFIED");

                System.out.println("ALL S3 TESTS PASSED");

            } finally {

                // Clean up temporary test picture
                service.deleteUserProfilePicture(userId);
            }
        }
    }

    // Helper method to generate test images
    private MockMultipartFile createTestImage(Color color)
            throws Exception {

        BufferedImage image = new BufferedImage(
                100, 100, BufferedImage.TYPE_INT_RGB);

        var graphics = image.createGraphics();

        try {
            graphics.setColor(color);
            graphics.fillRect(0, 0, 100, 100);
        } finally {
            graphics.dispose();
        }

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        ImageIO.write(image, "png", output);

        return new MockMultipartFile(
                "photo",
                "test-profile.png",
                "image/png",
                output.toByteArray()
        );
    }
}

