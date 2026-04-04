package com.shortenurl.service;

import com.shortenurl.config.AppProperties;
import com.shortenurl.model.Url;
import com.shortenurl.repository.ClickEventRepository;
import com.shortenurl.repository.UrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UrlServiceTest {

    @Mock UrlRepository urlRepository;
    @Mock ClickEventRepository clickEventRepository;
    @Mock Base62Encoder base62Encoder;

    private UrlService urlService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties(Duration.ofDays(30), "0 0 * * * *", "http://localhost:8080");
        urlService = new UrlService(urlRepository, clickEventRepository, base62Encoder, props);
    }

    @Test
    void createUrl_savesAndReturnsShortCode() {
        Url savedUrl = mock(Url.class);
        when(savedUrl.getId()).thenReturn(1L);
        when(savedUrl.getShortCode()).thenReturn("1");
        when(savedUrl.getOriginalUrl()).thenReturn("https://example.com");
        when(savedUrl.getCreatedAt()).thenReturn(Instant.now());
        when(savedUrl.getExpiresAt()).thenReturn(Instant.now().plusSeconds(86400));
        when(urlRepository.save(any(Url.class))).thenReturn(savedUrl);
        when(base62Encoder.encode(1L)).thenReturn("1");
        when(clickEventRepository.countByUrlId(any())).thenReturn(0L);

        var response = urlService.createUrl("https://example.com");

        verify(savedUrl).setShortCode("1");
        verify(urlRepository, times(2)).save(any());
        assertThat(response.shortCode()).isEqualTo("1");
        assertThat(response.originalUrl()).isEqualTo("https://example.com");
        assertThat(response.shortUrl()).isEqualTo("http://localhost:8080/1");
    }

    @Test
    void createUrl_rejectsInvalidUrl() {
        assertThatThrownBy(() -> urlService.createUrl("not-a-url"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void resolve_returnsOriginalUrl() {
        Url url = new Url("https://example.com", Instant.now(), Instant.now().plusSeconds(86400));
        when(urlRepository.findByShortCode("abc")).thenReturn(Optional.of(url));

        String result = urlService.resolve("abc");

        assertThat(result).isEqualTo("https://example.com");
    }

    @Test
    void resolve_returns404ForUnknownCode() {
        when(urlRepository.findByShortCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> urlService.resolve("unknown"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void resolve_returns410ForExpiredUrl() {
        Url url = new Url("https://example.com", Instant.now().minusSeconds(86400), Instant.now().minusSeconds(1));
        when(urlRepository.findByShortCode("expired")).thenReturn(Optional.of(url));

        assertThatThrownBy(() -> urlService.resolve("expired"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("410");
    }
}
