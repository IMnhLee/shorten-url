package com.shortenurl.service;

import com.shortenurl.dto.UrlStatsResponse;
import com.shortenurl.model.ClickEvent;
import com.shortenurl.model.Url;
import com.shortenurl.repository.ClickEventRepository;
import com.shortenurl.repository.UrlRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock UrlRepository urlRepository;
    @Mock ClickEventRepository clickEventRepository;
    @InjectMocks AnalyticsService analyticsService;

    @Test
    void recordClick_savesClickEvent() {
        Url url = mock(Url.class);
        when(urlRepository.findByShortCode("abc")).thenReturn(Optional.of(url));

        analyticsService.recordClick("abc", "https://google.com", "Mozilla/5.0", "127.0.0.1");

        ArgumentCaptor<ClickEvent> captor = ArgumentCaptor.forClass(ClickEvent.class);
        verify(clickEventRepository).save(captor.capture());
        ClickEvent event = captor.getValue();
        assertThat(event.getReferrer()).isEqualTo("https://google.com");
        assertThat(event.getUserAgent()).isEqualTo("Mozilla/5.0");
        assertThat(event.getIpAddress()).isEqualTo("127.0.0.1");
    }

    @Test
    void recordClick_ignoresUnknownShortCode() {
        when(urlRepository.findByShortCode("unknown")).thenReturn(Optional.empty());

        analyticsService.recordClick("unknown", null, null, null);

        verify(clickEventRepository, never()).save(any());
    }

    @Test
    void getStats_returnsTotalClicksAndTopReferrers() {
        UUID urlId = UUID.randomUUID();
        Url url = mock(Url.class);
        when(url.getId()).thenReturn(urlId);
        when(url.getShortCode()).thenReturn("abc");
        when(url.getOriginalUrl()).thenReturn("https://example.com");
        when(urlRepository.findByShortCode("abc")).thenReturn(Optional.of(url));
        when(clickEventRepository.countByUrlId(urlId)).thenReturn(42L);
        when(clickEventRepository.findTopReferrersByUrlId(urlId)).thenReturn(
                List.<Object[]>of(new Object[]{"https://google.com", 30L})
        );
        when(clickEventRepository.findTopUserAgentsByUrlId(urlId)).thenReturn(
                List.<Object[]>of(new Object[]{"Mozilla/5.0", 40L})
        );

        UrlStatsResponse stats = analyticsService.getStats("abc");

        assertThat(stats.totalClicks()).isEqualTo(42);
        assertThat(stats.topReferrers()).hasSize(1);
        assertThat(stats.topReferrers().get(0).referrer()).isEqualTo("https://google.com");
        assertThat(stats.topReferrers().get(0).count()).isEqualTo(30L);
        assertThat(stats.topUserAgents()).hasSize(1);
        assertThat(stats.topUserAgents().get(0).userAgent()).isEqualTo("Mozilla/5.0");
        assertThat(stats.topUserAgents().get(0).count()).isEqualTo(40L);
    }

    @Test
    void getStats_returns404ForUnknownCode() {
        when(urlRepository.findByShortCode("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analyticsService.getStats("unknown"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
