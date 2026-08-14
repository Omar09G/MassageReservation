package com.massagereservation.backend.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.exception.RateLimitExceededException;
import com.massagereservation.backend.security.service.TokenSessionService;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RateLimitServiceImplTest {

  @Mock private TokenSessionService tokenSessionService;

  private RateLimitServiceImpl service;
  private AppProperties appProperties;

  @BeforeEach
  void setUp() {
    appProperties = new AppProperties();
    service = new RateLimitServiceImpl(tokenSessionService, appProperties);
  }

  @Test
  void checkLoginLimit_underLimit_registersBothKeys() {
    when(tokenSessionService.readRateLimit("rate:login:1.2.3.4")).thenReturn(0L);
    when(tokenSessionService.readRateLimit("rate:login-user:user@mail.com")).thenReturn(0L);

    service.checkLoginLimit("User@mail.com", "1.2.3.4");

    verify(tokenSessionService).registerRateLimit("rate:login:1.2.3.4", Duration.ofMinutes(15));
    verify(tokenSessionService)
        .registerRateLimit("rate:login-user:user@mail.com", Duration.ofMinutes(15));
  }

  @Test
  void checkLoginLimit_ipExceeded_throwsRateLimitExceeded() {
    when(tokenSessionService.readRateLimit("rate:login:1.2.3.4")).thenReturn(5L);

    assertThatThrownBy(() -> service.checkLoginLimit("user@mail.com", "1.2.3.4"))
        .isInstanceOf(RateLimitExceededException.class)
        .hasMessageContaining("Rate limit exceeded");

    verify(tokenSessionService, never()).registerRateLimit(any(), any());
  }

  @Test
  void checkRegisterLimit_registersKey() {
    when(tokenSessionService.readRateLimit("rate:register:1.2.3.4")).thenReturn(0L);

    service.checkRegisterLimit("1.2.3.4");

    verify(tokenSessionService).registerRateLimit("rate:register:1.2.3.4", Duration.ofHours(1));
  }

  @Test
  void checkRegisterLimit_exceeded_throws() {
    when(tokenSessionService.readRateLimit("rate:register:1.2.3.4")).thenReturn(5L);

    assertThatThrownBy(() -> service.checkRegisterLimit("1.2.3.4"))
        .isInstanceOf(RateLimitExceededException.class);
  }

  @Test
  void checkRefreshLimit_registersKey() {
    when(tokenSessionService.readRateLimit("rate:refresh:7:1.2.3.4")).thenReturn(0L);

    service.checkRefreshLimit(7L, "1.2.3.4");

    verify(tokenSessionService).registerRateLimit("rate:refresh:7:1.2.3.4", Duration.ofMinutes(15));
  }

  @Test
  void checkOperationLimit_registersKey() {
    when(tokenSessionService.readRateLimit("rate:operation:BOOK:1.2.3.4")).thenReturn(0L);

    service.checkOperationLimit("BOOK", "1.2.3.4");

    verify(tokenSessionService)
        .registerRateLimit("rate:operation:BOOK:1.2.3.4", Duration.ofMinutes(3));
  }

  @Test
  void checkCatalogListLimit_registersKey() {
    when(tokenSessionService.readRateLimit("rate:catalog-list:cat:1.2.3.4")).thenReturn(0L);

    service.checkCatalogListLimit("cat", "1.2.3.4");

    verify(tokenSessionService)
        .registerRateLimit("rate:catalog-list:cat:1.2.3.4", Duration.ofMinutes(3));
  }

  @Test
  void checkOperationLimit_exceeded_throws() {
    when(tokenSessionService.readRateLimit("rate:operation:BOOK:1.2.3.4")).thenReturn(30L);

    assertThatThrownBy(() -> service.checkOperationLimit("BOOK", "1.2.3.4"))
        .isInstanceOf(RateLimitExceededException.class)
        .extracting("code")
        .isEqualTo("RATE_LIMIT_EXCEEDED");
  }
}
