package com.eduaudit.be.security;

import com.eduaudit.be.common.exception.AppException;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Date;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";
    private final RedisTemplate<String, String> redisTemplate;
    private final JwtProvider jwtProvider;

    /**
     * Add token to blacklist with TTL matching token expiration
     */
    public boolean blacklistToken(String token) {
        if (!StringUtils.hasText(token)) {
            log.warn("Token blacklist business failure: empty token");
            return false;
        }

        try {
            Claims claims = jwtProvider.parseToken(token);
            Date expirationDate = claims.getExpiration();
            if (expirationDate == null) {
                log.warn("Token blacklist business failure: missing expiration claim");
                return false;
            }

            long timeToLiveSeconds = calculateTimeToLive(expirationDate);

            if (timeToLiveSeconds <= 0) {
                log.warn("Token blacklist business failure: token already expired");
                return false;
            }

            String blacklistKey = TOKEN_BLACKLIST_PREFIX + token;
            redisTemplate.opsForValue().set(blacklistKey, "blacklisted", timeToLiveSeconds, TimeUnit.SECONDS);
            return true;
        } catch (AppException e) {
            log.warn("Token blacklist business failure: {}", e.getErrorCode());
            return false;
        } catch (Exception e) {
            log.error("Token blacklist system failure", e);
            return false;
        }
    }

    /**
     * Check if token is blacklisted
     */
    public boolean isTokenBlacklisted(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }

        try {
            String blacklistKey = TOKEN_BLACKLIST_PREFIX + token;
            return Boolean.TRUE.equals(redisTemplate.hasKey(blacklistKey));
        } catch (Exception e) {
            log.error("Token blacklist lookup system failure", e);
            return false;
        }
    }

    /**
     * Calculate the time to live in seconds
     */
    private long calculateTimeToLive(Date expirationDate) {
        long currentTimeMillis = System.currentTimeMillis();
        long expirationTimeMillis = expirationDate.getTime();
        return (expirationTimeMillis - currentTimeMillis) / 1000;
    }
}
