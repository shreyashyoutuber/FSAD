package com.bharathome.database.service;

import com.bharathome.database.dto.RoomMakeoverResponse;
import com.bharathome.database.exception.PlannerServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.containsString;

class RoomMakeoverServiceTest {
    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a, 1, 2, 3
    };

    @Test
    void rejectsImageWhoseContentDoesNotMatchItsMimeType() {
        RoomMakeoverService service = serviceWithKey();
        MockMultipartFile image = new MockMultipartFile("image", "room.png", "image/png", "not a png".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.generate(image, ""))
                .isInstanceOf(PlannerServiceException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void sendsUploadedPhotoAndOptionalStyleToGeminiAndReturnsGeneratedImage() {
        RoomMakeoverService service = serviceWithKey();
        RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(service, "restTemplate");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate).build();
        String encodedInput = Base64.getEncoder().encodeToString(PNG_BYTES);
        String encodedOutput = Base64.getEncoder().encodeToString("generated image".getBytes(StandardCharsets.UTF_8));
        server.expect(requestTo("https://generativelanguage.googleapis.com/v1beta/interactions"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(jsonPath("$.model").value("gemini-3.1-flash-lite-image"))
                .andExpect(jsonPath("$.input[0].text", containsString("warm colors")))
                .andExpect(jsonPath("$.input[1].data").value(encodedInput))
                .andExpect(jsonPath("$.input[1].mime_type").value("image/png"))
                .andRespond(withSuccess("""
                        {"output_image":{"data":"%s","mime_type":"image/png"}}
                        """.formatted(encodedOutput), org.springframework.http.MediaType.APPLICATION_JSON));

        RoomMakeoverResponse response = service.generate(
                new MockMultipartFile("image", "room.png", "image/png", PNG_BYTES),
                "  warm colors  ");

        server.verify();
        assertThat(response.imageData()).isEqualTo(encodedOutput);
        assertThat(response.mimeType()).isEqualTo("image/png");
    }

    private RoomMakeoverService serviceWithKey() {
        RoomMakeoverService service = new RoomMakeoverService(new RestTemplateBuilder());
        ReflectionTestUtils.setField(service, "apiKey", "test-key");
        ReflectionTestUtils.setField(service, "imageModel", "gemini-3.1-flash-lite-image");
        return service;
    }
}
