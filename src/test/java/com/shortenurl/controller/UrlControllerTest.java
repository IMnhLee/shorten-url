package com.shortenurl.controller;

import com.shortenurl.dto.UrlResponse;
import com.shortenurl.dto.UrlStatsResponse;
import com.shortenurl.service.AnalyticsService;
import com.shortenurl.service.UrlService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UrlController.class)
class UrlControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean UrlService urlService;
    @MockitoBean AnalyticsService analyticsService;

    @Test
    void createUrl_returns201WithUrlResponse() throws Exception {
        var response = new UrlResponse("1", "http://localhost:8080/1", "https://example.com",
                Instant.parse("2026-04-04T00:00:00Z"), Instant.parse("2026-05-04T00:00:00Z"), 0);
        when(urlService.createUrl("https://example.com")).thenReturn(response);

        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"https://example.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value("1"))
                .andExpect(jsonPath("$.shortUrl").value("http://localhost:8080/1"))
                .andExpect(jsonPath("$.originalUrl").value("https://example.com"));
    }

    @Test
    void createUrl_returns400ForInvalidUrl() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\": \"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getUrl_returnsUrlDetails() throws Exception {
        var response = new UrlResponse("abc", "http://localhost:8080/abc", "https://example.com",
                Instant.parse("2026-04-04T00:00:00Z"), Instant.parse("2026-05-04T00:00:00Z"), 5);
        when(urlService.getUrl("abc")).thenReturn(response);

        mockMvc.perform(get("/api/urls/abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(5));
    }

    @Test
    void deleteUrl_returns204() throws Exception {
        mockMvc.perform(delete("/api/urls/abc"))
                .andExpect(status().isNoContent());

        verify(urlService).deleteUrl("abc");
    }

    @Test
    void listUrls_returnsPaginatedResults() throws Exception {
        var response = new UrlResponse("abc", "http://localhost:8080/abc", "https://example.com",
                Instant.parse("2026-04-04T00:00:00Z"), Instant.parse("2026-05-04T00:00:00Z"), 0);
        when(urlService.listUrls(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(response)));

        mockMvc.perform(get("/api/urls"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].shortCode").value("abc"));
    }

    @Test
    void getStats_returnsStatsResponse() throws Exception {
        var stats = new UrlStatsResponse("abc", "https://example.com", 42, List.of(), List.of());
        when(analyticsService.getStats("abc")).thenReturn(stats);

        mockMvc.perform(get("/api/urls/abc/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalClicks").value(42));
    }
}
