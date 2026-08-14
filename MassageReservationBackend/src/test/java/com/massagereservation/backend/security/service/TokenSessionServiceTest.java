package com.massagereservation.backend.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.config.AppProperties;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
class TokenSessionServiceTest {

  @Mock private StringRedisTemplate redisTemplate;
  @Mock private ValueOperations<String, String> valueOperations;

  private TokenSessionService service;
  private AppProperties appProperties;

  @BeforeEach
  void setUp() {
    appProperties = new AppProperties();
    service = new TokenSessionService(redisTemplate, appProperties);
    org.mockito.Mockito.lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
  }

  @Test
  void storeAccessToken_setsAccessAndSessionKeys() {
    service.storeAccessToken(10L, "session-1", "acc-tok");

    verify(valueOperations)
        .set(
            "auth:access:acc-tok",
            "session-1",
            appProperties.getSecurity().getJwt().getAccessTokenExpiration());
    verify(valueOperations)
        .set(
            "auth:user-session:10",
            "session-1",
            appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
  }

  @Test
  void storeRefreshToken_setsRefreshAndSessionKeys() {
    service.storeRefreshToken(10L, "session-1", "ref-tok");

    verify(valueOperations)
        .set(
            "auth:refresh:ref-tok",
            "session-1",
            appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
    verify(valueOperations)
        .set(
            "auth:user-session:10",
            "session-1",
            appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
  }

  @Test
  void isSessionActive_returnsTrueWhenMatches() {
    when(valueOperations.get("auth:user-session:10")).thenReturn("session-1");

    assertThat(service.isSessionActive(10L, "session-1")).isTrue();
  }

  @Test
  void isSessionActive_returnsFalseWhenDifferentOrNull() {
    when(valueOperations.get("auth:user-session:10")).thenReturn("session-other");

    assertThat(service.isSessionActive(10L, "session-1")).isFalse();
    assertThat(service.isSessionActive(10L, null)).isFalse();
  }

  @Test
  void isTokenActive_checksCorrectRedisKey() {
    when(valueOperations.get("auth:refresh:ref-tok")).thenReturn("session-1");
    when(valueOperations.get("auth:access:acc-tok")).thenReturn(null);

    assertThat(service.isTokenActive("ref-tok", true)).isTrue();
    assertThat(service.isTokenActive("acc-tok", false)).isFalse();
  }

  @Test
  void invalidateUserSessions_deletesSessionKey() {
    service.invalidateUserSessions(10L);

    verify(redisTemplate).delete("auth:user-session:10");
  }

  @Test
  void invalidateToken_deletesCorrectKey() {
    service.invalidateToken("ref-tok", true);
    service.invalidateToken("acc-tok", false);

    verify(redisTemplate).delete("auth:refresh:ref-tok");
    verify(redisTemplate).delete("auth:access:acc-tok");
  }

  @Test
  void markRefreshTokenUsed_setsUsedKey() {
    service.markRefreshTokenUsed("ref-tok");

    verify(valueOperations)
        .set(
            "auth:refresh-used:ref-tok",
            "ref-tok",
            appProperties.getSecurity().getJwt().getRefreshTokenExpiration());
  }

  @Test
  void isRefreshTokenUsed_returnsTrueWhenPresent() {
    when(valueOperations.get("auth:refresh-used:ref-tok")).thenReturn("ref-tok");
    when(valueOperations.get("auth:refresh-used:other")).thenReturn(null);

    assertThat(service.isRefreshTokenUsed("ref-tok")).isTrue();
    assertThat(service.isRefreshTokenUsed("other")).isFalse();
  }

  @Test
  void registerRateLimit_firstAttempt_setsExpiration() {
    when(valueOperations.increment("rate:login:1.2.3.4")).thenReturn(1L);

    service.registerRateLimit("rate:login:1.2.3.4", Duration.ofMinutes(15));

    verify(valueOperations).increment("rate:login:1.2.3.4");
    verify(redisTemplate).expire("rate:login:1.2.3.4", Duration.ofMinutes(15));
  }

  @Test
  void registerRateLimit_subsequentAttempts_noExpiration() {
    when(valueOperations.increment("rate:login:1.2.3.4")).thenReturn(3L);

    service.registerRateLimit("rate:login:1.2.3.4", Duration.ofMinutes(15));

    verify(redisTemplate, org.mockito.Mockito.never())
        .expire(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
  }

  @Test
  void readRateLimit_returnsCountWhenPresent() {
    when(valueOperations.get("rate:login:1.2.3.4")).thenReturn("5");

    assertThat(service.readRateLimit("rate:login:1.2.3.4")).isEqualTo(5L);
  }

  @Test
  void readRateLimit_returnsZeroWhenAbsent() {
    when(valueOperations.get("rate:login:1.2.3.4")).thenReturn(null);

    assertThat(service.readRateLimit("rate:login:1.2.3.4")).isEqualTo(0L);
  }
}
