package com.shortenurl.service;

import com.shortenurl.config.AppProperties;
import com.shortenurl.dto.UrlResponse;
import com.shortenurl.model.Url;
import com.shortenurl.repository.ClickEventRepository;
import com.shortenurl.repository.UrlRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.net.MalformedURLException;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;

@Service
public class UrlService {

    private final UrlRepository urlRepository;
    private final ClickEventRepository clickEventRepository;
    private final Base62Encoder base62Encoder;
    private final AppProperties appProperties;

    public UrlService(UrlRepository urlRepository, ClickEventRepository clickEventRepository,
                      Base62Encoder base62Encoder, AppProperties appProperties) {
        this.urlRepository = urlRepository;
        this.clickEventRepository = clickEventRepository;
        this.base62Encoder = base62Encoder;
        this.appProperties = appProperties;
    }

    @Transactional
    public UrlResponse createUrl(String originalUrl) {
        validateUrl(originalUrl);

        Optional<Url> foundUrl = urlRepository.findByOriginalUrl(originalUrl);

        if (foundUrl.isPresent()) {
            Url existingUrl = foundUrl.get();
            return toResponse(existingUrl, clickEventRepository.countByUrlId(existingUrl.getId()));
        }

        Instant now = Instant.now();
        Instant expiresAt = now.plus(appProperties.defaultTtl());

        Url url = new Url(originalUrl, now, expiresAt);
        url = urlRepository.save(url);

        String shortCode = base62Encoder.encode(url.getId().getMostSignificantBits() & Long.MAX_VALUE);
        url.setShortCode(shortCode);
        url = urlRepository.save(url);

        return toResponse(url, 0L);
    }

    @Transactional(readOnly = true)
    public String resolve(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found"));

        if (url.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.GONE, "Short URL has expired");
        }

        return url.getOriginalUrl();
    }

    @Transactional(readOnly = true)
    public UrlResponse getUrl(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found"));
        long clickCount = clickEventRepository.countByUrlId(url.getId());
        return toResponse(url, clickCount);
    }

    @Transactional
    public void deleteUrl(String shortCode) {
        Url url = urlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Short URL not found"));
        urlRepository.delete(url);
    }

    @Transactional(readOnly = true)
    public Page<UrlResponse> listUrls(Pageable pageable) {
        return urlRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(url -> {
                    long clickCount = clickEventRepository.countByUrlId(url.getId());
                    return toResponse(url, clickCount);
                });
    }

    private void validateUrl(String url) {
        try {
            var parsed = URI.create(url).toURL();
            String scheme = parsed.getProtocol();
            if (!"http".equals(scheme) && !"https".equals(scheme)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "URL must use http or https scheme");
            }
        } catch (MalformedURLException | IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid URL: " + url);
        }
    }

    private UrlResponse toResponse(Url url, long clickCount) {
        String shortUrl = appProperties.baseUrl() + "/" + url.getShortCode();
        return new UrlResponse(
                url.getShortCode(),
                shortUrl,
                url.getOriginalUrl(),
                url.getCreatedAt(),
                url.getExpiresAt(),
                clickCount
        );
    }
}
