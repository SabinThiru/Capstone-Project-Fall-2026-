
package com.campuspath.backend.storage;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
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

            // Create a temporary test image
            BufferedImage image = new BufferedImage(
                    100, 100, BufferedImage.TYPE_INT_RGB);

            ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

            ImageIO.write(image, "png", output);

            byte[] imageBytes = output.toByteArray();

            MockMultipartFile file = new MockMultipartFile(
                    "file",
                    "test-profile.png",
                    "image/png",
                    imageBytes
            );

            String key = null;
            HttpClient httpClient = HttpClient.newHttpClient();

            try {

                // TEST 1: Upload
                key = service.uploadProfilePicture(
                        file, "test-" + UUID.randomUUID());

                assertNotNull(key);

                System.out.println("UPLOAD SUCCESS: " + key);

                // TEST 2: Retrieve
                String url = service.generatePresignedUrl(key);

                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .GET()
                        .build();

                HttpResponse<byte[]> response =
                        httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofByteArray()
                        );

                assertEquals(200, response.statusCode());
                assertArrayEquals(imageBytes, response.body());

                System.out.println("RETRIEVAL SUCCESS");

                // TEST 3: Delete
                service.deleteProfilePicture(key);

                HttpResponse<byte[]> deletedResponse =
                        httpClient.send(
                                request,
                                HttpResponse.BodyHandlers.ofByteArray()
                        );

                assertTrue(
                        deletedResponse.statusCode() == 403 ||
                                deletedResponse.statusCode() == 404
                );

                System.out.println("DELETION SUCCESS");
                System.out.println("ALL S3 TESTS PASSED");

            } finally {
                // Clean up even if a test fails
                if (key != null) {
                    service.deleteProfilePicture(key);
                }
            }
        }
    }
}

