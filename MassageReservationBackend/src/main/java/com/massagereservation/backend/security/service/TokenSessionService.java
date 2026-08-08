package com.massagereservation.backend.security.service;

import com.massagereservation.backend.config.AppProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenSessionService {

    private final StringRedisTemplate redisTemplate;
    private final AppProperties appProperties;

    public void storeAccessToken(Long userId, String sessionId, String tokenId) {
        redisTemplate.opsForValue().set(accessKey(tokenId), sessionId, appProperties.getSecurity().getJwt().getAccessTokenExpiration());
        redisTemplate.opsForValue().set(userSessionKey(userId), sessionId, appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
    }

    public void storeRefreshToken(Long userId, String sessionId, String tokenId) {
        redisTemplate.opsForValue().set(refreshKey(tokenId), sessionId, appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
        redisTemplate.opsForValue().set(userSessionKey(userId), sessionId, appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
    }

    public boolean isSessionActive(Long userId, String sessionId) {
        String value = redisTemplate.opsForValue().get(userSessionKey(userId));
        return sessionId != null && sessionId.equals(value);
    }

    public boolean isTokenActive(String tokenId, boolean refreshToken) {
        String value = redisTemplate.opsForValue().get(refreshToken ? refreshKey(tokenId) : accessKey(tokenId));
        return value != null;
    }

    public void invalidateUserSessions(Long userId) {
        redisTemplate.delete(userSessionKey(userId));
    }

    public void invalidateToken(String tokenId, boolean refreshToken) {
        redisTemplate.delete(refreshToken ? refreshKey(tokenId) : accessKey(tokenId));
    }

    public void registerRateLimit(String key, Duration duration) {
        Long current = redisTemplate.opsForValue().increment(key);
        if (current != null && current == 1L) {
            redisTemplate.expire(key, duration);
        }
    }

    public long readRateLimit(String key) {
        String value = redisTemplate.opsForValue().get(key);
        return value == null ? 0 : Long.parseLong(value);
    }

    private String accessKey(String tokenId) {
        return "auth:access:" + tokenId;
    }

    private String refreshKey(String tokenId) {
        return "auth:refresh:" + tokenId;
    }

    private String userSessionKey(Long userId) {
        return "auth:user-session:" + userId;
    }
}
