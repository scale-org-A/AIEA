package com.eduaudit.be.common.util;

import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;

public final class SafeMediaTypeResolver {

    private SafeMediaTypeResolver() {
    }

    public static MediaType resolve(String rawContentType, String fallbackContentType) {
        return MediaType.parseMediaType(normalize(rawContentType, fallbackContentType));
    }

    public static String normalize(String rawContentType, String fallbackContentType) {
        String fallback = StringUtils.hasText(fallbackContentType)
                ? fallbackContentType.trim()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        String candidate = normalizeCandidate(rawContentType);
        if (candidate != null) {
            return candidate;
        }

        String normalizedFallback = normalizeCandidate(fallback);
        return normalizedFallback != null ? normalizedFallback : MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    private static String normalizeCandidate(String contentType) {
        if (!StringUtils.hasText(contentType)) {
            return null;
        }

        String trimmed = contentType.trim();
        try {
            return MediaType.parseMediaType(trimmed).toString();
        } catch (IllegalArgumentException ignored) {
            int separatorIndex = trimmed.indexOf(';');
            if (separatorIndex <= 0) {
                return null;
            }

            String baseType = trimmed.substring(0, separatorIndex).trim();
            if (!StringUtils.hasText(baseType)) {
                return null;
            }

            try {
                return MediaType.parseMediaType(baseType).toString();
            } catch (IllegalArgumentException ignoredAgain) {
                return null;
            }
        }
    }
}
