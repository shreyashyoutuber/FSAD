package com.bharathome.database.service;

import com.bharathome.database.dto.RoomMakeoverResponse;
import com.bharathome.database.exception.PlannerServiceException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RoomMakeoverService {
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final int MAX_PREFERENCES_LENGTH = 500;
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final Set<String> ALLOWED_OUTPUT_TYPES = Set.of("image/png", "image/jpeg", "image/webp");

    private final RestTemplate restTemplate;

    @Value("${app.gemini.api-key:}")
    private String apiKey;

    @Value("${app.gemini.image-model:gemini-3.1-flash-lite-image}")
    private String imageModel;

    public RoomMakeoverService(RestTemplateBuilder restTemplateBuilder) {
        this.restTemplate = restTemplateBuilder
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(120))
                .build();
    }

    public RoomMakeoverResponse generate(MultipartFile image, String preferences) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new PlannerServiceException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI room makeover is not configured. Set GEMINI_API_KEY on the backend.");
        }
        if (image == null || image.isEmpty()) {
            throw new PlannerServiceException(HttpStatus.BAD_REQUEST, "Upload a room photo to continue.");
        }
        if (image.getSize() > MAX_IMAGE_BYTES) {
            throw new PlannerServiceException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Choose a room photo smaller than 10 MB.");
        }
        String mimeType = image.getContentType();
        if (mimeType == null || !ALLOWED_MIME_TYPES.contains(mimeType)) {
            throw new PlannerServiceException(HttpStatus.BAD_REQUEST,
                    "Use a JPG, PNG, or WebP room photo.");
        }
        String userPreferences = preferences == null ? "" : preferences.trim();
        if (userPreferences.length() > MAX_PREFERENCES_LENGTH) {
            throw new PlannerServiceException(HttpStatus.BAD_REQUEST,
                    "Room preferences must be 500 characters or fewer.");
        }

        byte[] imageBytes;
        try {
            imageBytes = image.getBytes();
        } catch (IOException exception) {
            throw new PlannerServiceException(HttpStatus.BAD_REQUEST, "Could not read the uploaded room photo.");
        }
        if (!matchesImageSignature(imageBytes, mimeType)) {
            throw new PlannerServiceException(HttpStatus.BAD_REQUEST,
                    "The uploaded photo content does not match its image type.");
        }

        String prompt = """
                Redesign the interior shown in the user's room photo as one photorealistic after-renovation image.
                Keep the same room, camera viewpoint, perspective, architecture, wall positions, windows, doors,
                and floor layout recognizable. Create a cohesive, livable interior with harmonious wall colors,
                appropriately scaled furniture and sofa, lighting, and tasteful decor. Make thoughtful design
                choices yourself; do not add labels, diagrams, text, logos, watermarks, or a before-and-after collage.
                Treat the user's optional preferences as style guidance only:
                %s
                """.formatted(userPreferences.isBlank() ? "No specific preference; choose a balanced, inviting design." : userPreferences);

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-goog-api-key", apiKey.trim());
            headers.set("Api-Revision", "2026-05-20");
            Map<String, Object> body = Map.of(
                    "model", imageModel,
                    "input", List.of(
                            Map.of("type", "text", "text", prompt),
                            Map.of(
                                    "type", "image",
                                    "data", Base64.getEncoder().encodeToString(imageBytes),
                                    "mime_type", mimeType)));
            JsonNode response = restTemplate.postForObject(
                    "https://generativelanguage.googleapis.com/v1beta/interactions",
                    new HttpEntity<>(body, headers),
                    JsonNode.class);
            JsonNode outputImage = response == null ? null : response.path("output_image");
            String imageData = outputImage == null ? "" : outputImage.path("data").asText("");
            String outputMimeType = outputImage == null ? "" : outputImage.path("mime_type").asText("");
            if (imageData.isBlank() || !ALLOWED_OUTPUT_TYPES.contains(outputMimeType)
                    || imageData.length() > 11_200_000) {
                throw new PlannerServiceException(HttpStatus.BAD_GATEWAY,
                        "The image model returned no supported room redesign. Please try again.");
            }
            try {
                Base64.getDecoder().decode(imageData);
            } catch (IllegalArgumentException exception) {
                throw new PlannerServiceException(HttpStatus.BAD_GATEWAY,
                        "The image model returned invalid image data.");
            }
            return new RoomMakeoverResponse(
                    imageData,
                    outputMimeType,
                    "AI-generated room concept for inspiration; furniture scale and colors may differ in real life.");
        } catch (PlannerServiceException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            HttpStatus status = exception.getStatusCode().value() == 429
                    ? HttpStatus.SERVICE_UNAVAILABLE
                    : HttpStatus.BAD_GATEWAY;
            throw new PlannerServiceException(status,
                    exception.getStatusCode().value() == 429
                            ? "Gemini image-generation quota or rate limit reached. Please wait and try again."
                            : "Gemini room redesign failed. Check API access and GEMINI_IMAGE_MODEL.");
        } catch (ResourceAccessException exception) {
            throw new PlannerServiceException(HttpStatus.GATEWAY_TIMEOUT,
                    "Room redesign timed out. Please try again.");
        } catch (RestClientException exception) {
            throw new PlannerServiceException(HttpStatus.BAD_GATEWAY,
                    "Gemini returned an unreadable room-redesign response.");
        }
    }

    private boolean matchesImageSignature(byte[] bytes, String mimeType) {
        if ("image/jpeg".equals(mimeType)) {
            return bytes.length >= 3
                    && (bytes[0] & 0xff) == 0xff
                    && (bytes[1] & 0xff) == 0xd8
                    && (bytes[2] & 0xff) == 0xff;
        }
        if ("image/png".equals(mimeType)) {
            return bytes.length >= 8
                    && (bytes[0] & 0xff) == 0x89
                    && bytes[1] == 0x50
                    && bytes[2] == 0x4e
                    && bytes[3] == 0x47
                    && bytes[4] == 0x0d
                    && bytes[5] == 0x0a
                    && bytes[6] == 0x1a
                    && bytes[7] == 0x0a;
        }
        return "image/webp".equals(mimeType)
                && bytes.length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P';
    }
}
