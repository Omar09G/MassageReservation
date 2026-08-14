package com.massagereservation.backend.security.service;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.util.GenericCodeRedis;
import java.time.Duration;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenSessionService {

  private final StringRedisTemplate redisTemplate;
  private final AppProperties appProperties;

  public void storeAccessToken(Long userId, String sessionId, String tokenId) {
    redisTemplate
        .opsForValue()
        .set(
            Objects.requireNonNull(accessKey(tokenId)),
            Objects.requireNonNull(sessionId),
            Objects.requireNonNull(
                appProperties.getSecurity().getJwt().getAccessTokenExpiration()));
    redisTemplate
        .opsForValue()
        .set(
            Objects.requireNonNull(userSessionKey(userId)),
            Objects.requireNonNull(sessionId),
            Objects.requireNonNull(
                appProperties.getSecurity().getJwt().getRefreshTokenExpiration()));
  }

  public void storeRefreshToken(Long userId, String sessionId, String tokenId) {
    redisTemplate
        .opsForValue()
        .set(
            Objects.requireNonNull(refreshKey(tokenId)),
            Objects.requireNonNull(sessionId),
            Objects.requireNonNull(
                appProperties.getSecurity().getJwt().getRefreshTokenExpiration()));
    redisTemplate
        .opsForValue()
        .set(
            Objects.requireNonNull(userSessionKey(userId)),
            Objects.requireNonNull(sessionId),
            Objects.requireNonNull(
                appProperties.getSecurity().getJwt().getRefreshTokenExpiration()));
  }

  public boolean isSessionActive(Long userId, String sessionId) {
    String value = redisTemplate.opsForValue().get(Objects.requireNonNull(userSessionKey(userId)));
    return sessionId != null && sessionId.equals(value);
  }

  public boolean isTokenActive(String tokenId, boolean refreshToken) {
    String value =
        redisTemplate
            .opsForValue()
            .get(Objects.requireNonNull(refreshToken ? refreshKey(tokenId) : accessKey(tokenId)));
    return value != null;
  }

  public void invalidateUserSessions(Long userId) {
    redisTemplate.delete(Objects.requireNonNull(userSessionKey(userId)));
  }

  public void invalidateToken(String tokenId, boolean refreshToken) {
    redisTemplate.delete(
        Objects.requireNonNull(refreshToken ? refreshKey(tokenId) : accessKey(tokenId)));
  }

  public void markRefreshTokenUsed(String tokenId) {
    redisTemplate
        .opsForValue()
        .set(
            Objects.requireNonNull(refreshUsedKey(tokenId)),
            Objects.requireNonNull(tokenId),
            Objects.requireNonNull(
                appProperties.getSecurity().getJwt().getRefreshTokenExpiration()));
  }

  public boolean isRefreshTokenUsed(String tokenId) {
    return redisTemplate.opsForValue().get(Objects.requireNonNull(refreshUsedKey(tokenId))) != null;
  }

  public void registerRateLimit(String key, Duration duration) {
    Long current = redisTemplate.opsForValue().increment(Objects.requireNonNull(key));
    if (current != null && current == 1L) {
      redisTemplate.expire(Objects.requireNonNull(key), Objects.requireNonNull(duration));
    }
  }

  public long readRateLimit(String key) {
    String value = redisTemplate.opsForValue().get(Objects.requireNonNull(key));
    return value == null ? 0 : Long.parseLong(value);
  }

  private String accessKey(String tokenId) {
    return GenericCodeRedis.AUTH_ACCESS + tokenId;
  }

  private String refreshKey(String tokenId) {
    return GenericCodeRedis.AUTH_REFRESH + tokenId;
  }

  private String refreshUsedKey(String tokenId) {
    return GenericCodeRedis.AUTH_REFRESH_USED + tokenId;
  }

  private String userSessionKey(Long userId) {
    return GenericCodeRedis.AUTH_USER_SESSION + userId;
  }
}
