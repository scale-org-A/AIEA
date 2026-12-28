package com.eduaudit.be.security;

import com.eduaudit.be.common.exception.AppException;
import com.eduaudit.be.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.Date;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;
    @Mock
    private JwtProvider jwtProvider;
    @Mock
    private ValueOperations<String, String> valueOperations;

    @InjectMocks
    private TokenBlacklistService tokenBlacklistService;

    @Test
    void blacklistTokenSuccessReturnsTrue() {
        String token = "valid-token";
        Claims claims = mock(Claims.class);
        when(jwtProvider.parseToken(token)).thenReturn(claims);
        when(claims.getExpiration()).thenReturn(new Date(System.currentTimeMillis() + 60_000));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        boolean result = tokenBlacklistService.blacklistToken(token);

        assertThat(result).isTrue();

        ArgumentCaptor<Long> ttlCaptor = ArgumentCaptor.forClass(Long.class);
        verify(valueOperations).set(eq("token:blacklist:" + token), eq("blacklisted"), ttlCaptor.capture(), eq(TimeUnit.SECONDS));
        assertThat(ttlCaptor.getValue()).isPositive();
    }

    @Test
    void blacklistTokenBusinessFailureReturnsFalse() {
        String token = "invalid-token";
        when(jwtProvider.parseToken(token)).thenThrow(new AppException(ErrorCode.INVALID_TOKEN));

        boolean result = tokenBlacklistService.blacklistToken(token);

        assertThat(result).isFalse();
        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void blacklistTokenSystemFailureReturnsFalse() {
        String token = "valid-token";
        Claims claims = mock(Claims.class);
        when(jwtProvider.parseToken(token)).thenReturn(claims);
        when(claims.getExpiration()).thenReturn(new Date(System.currentTimeMillis() + 60_000));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        doThrow(new RuntimeException("redis down"))
                .when(valueOperations)
                .set(eq("token:blacklist:" + token), eq("blacklisted"), anyLong(), eq(TimeUnit.SECONDS));

        boolean result = tokenBlacklistService.blacklistToken(token);

        assertThat(result).isFalse();
    }

    @Test
    void isTokenBlacklistedReturnsFalseWhenRedisFails() {
        String token = "access-token";
        when(redisTemplate.hasKey(startsWith("token:blacklist:")))
                .thenThrow(new RuntimeException("redis down"));

        boolean result = tokenBlacklistService.isTokenBlacklisted(token);

        assertThat(result).isFalse();
    }

    @Test
    void isTokenBlacklistedReturnsFalseForEmptyToken() {
        boolean result = tokenBlacklistService.isTokenBlacklisted(" ");

        assertThat(result).isFalse();
        verify(redisTemplate, never()).hasKey(startsWith("token:blacklist:"));
    }
}
