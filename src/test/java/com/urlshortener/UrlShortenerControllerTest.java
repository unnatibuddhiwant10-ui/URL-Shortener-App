package com.urlshortener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.urlshortener.entity.ShortUrl;
import com.urlshortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class UrlShortenerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShortUrlRepository shortUrlRepository;

    @BeforeEach
    void cleanDb() {
        shortUrlRepository.deleteAll();
    }

    @Test
    void testShortenRedirectAndClickTracking() throws Exception {
        String body = """
                {
                  "originalUrl": "https://spring.io/projects/spring-boot",
                  "customAlias": "springboot"
                }
                """;

        MvcResult createResult = mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode", is("springboot")))
                .andExpect(jsonPath("$.originalUrl", is("https://spring.io/projects/spring-boot")))
                .andExpect(jsonPath("$.clickCount", is(0)))
                .andReturn();

        JsonNode created = objectMapper.readTree(createResult.getResponse().getContentAsString());
        String code = created.get("shortCode").asText();

        // Redirect twice and verify clicks are tracked
        mockMvc.perform(get("/" + code)
                        .header("User-Agent", "JUnit-Test-Client")
                        .header("Referer", "https://localhost/demo"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://spring.io/projects/spring-boot"));

        mockMvc.perform(get("/" + code))
                .andExpect(status().isFound());

        mockMvc.perform(get("/api/v1/urls/" + code + "/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks", is(2)))
                .andExpect(jsonPath("$.recentClicks", hasSize(2)));
    }

    @Test
    void testDuplicateAliasAndInvalidUrlValidation() throws Exception {
        String valid = """
                {
                  "originalUrl": "https://example.com/docs",
                  "customAlias": "docs123"
                }
                """;

        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isCreated());

        // Duplicate custom alias -> 409 Conflict
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(valid))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already in use")));

        // Invalid URL -> 400 Bad Request
        String invalidUrl = """
                {
                  "originalUrl": "not-a-valid-domain"
                }
                """;
        mockMvc.perform(post("/api/v1/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidUrl))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testExpiredLinkAndDelete() throws Exception {
        ShortUrl expired = new ShortUrl();
        expired.setShortCode("oldlink");
        expired.setOriginalUrl("https://example.org");
        expired.setExpiresAt(LocalDateTime.now().minusMinutes(5));
        shortUrlRepository.save(expired);

        mockMvc.perform(get("/oldlink"))
                .andExpect(status().isGone());

        mockMvc.perform(delete("/api/v1/urls/oldlink"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/oldlink"))
                .andExpect(status().isNotFound());
    }
}
