package com.shortenurl.controller;

import com.shortenurl.service.AnalyticsService;
import com.shortenurl.service.UrlService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RedirectController.class)
class RedirectControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean UrlService urlService;
    @MockitoBean AnalyticsService analyticsService;

    @Test
    void redirect_returns302WithLocationHeader() throws Exception {
        when(urlService.resolve("abc")).thenReturn("https://example.com");

        mockMvc.perform(get("/abc"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com"));

        verify(analyticsService).recordClick(eq("abc"), any(), any(), any());
    }

    @Test
    void redirect_returns404ForUnknownCode() throws Exception {
        when(urlService.resolve("unknown")).thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));

        mockMvc.perform(get("/unknown"))
                .andExpect(status().isNotFound());
    }

    @Test
    void redirect_returns410ForExpiredUrl() throws Exception {
        when(urlService.resolve("expired")).thenThrow(new ResponseStatusException(HttpStatus.GONE));

        mockMvc.perform(get("/expired"))
                .andExpect(status().isGone());
    }
}
