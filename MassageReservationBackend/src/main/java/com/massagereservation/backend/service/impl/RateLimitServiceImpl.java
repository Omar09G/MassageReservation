package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.exception.RateLimitExceededException;
import com.massagereservation.backend.security.service.TokenSessionService;
import com.massagereservation.backend.service.RateLimitService;
import com.massagereservation.backend.util.GenericCodeRedis;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

  private final TokenSessionService tokenSessionService;
  private final AppProperties appProperties;

  @Override
  public void checkLoginLimit(String email, String remoteIp) {
    validate(
        GenericCodeRedis.RATE_LIMIT_LOGIN + remoteIp,
        appProperties.getSecurity().getRateLimit().getLogin());
    validate(
        GenericCodeRedis.RATE_LIMIT_LOGIN_USER + email.toLowerCase(),
        appProperties.getSecurity().getRateLimit().getLogin());
  }

  @Override
  public void checkRegisterLimit(String remoteIp) {
    validate(
        GenericCodeRedis.RATE_LIMIT_REGISTER + remoteIp,
        appProperties.getSecurity().getRateLimit().getRegister());
  }

  @Override
  public void checkRefreshLimit(Long userId, String remoteIp) {
    validate(
        GenericCodeRedis.RATE_LIMIT_REFRESH + userId + ":" + remoteIp,
        appProperties.getSecurity().getRateLimit().getRefresh());
  }

  @Override
  public void checkOperationLimit(String operationKey, String remoteIp) {
    validate(
        GenericCodeRedis.RATE_LIMIT_OPERATION + operationKey + ":" + remoteIp,
        appProperties.getSecurity().getRateLimit().getOperation());
  }

  @Override
  public void checkCatalogListLimit(String operationKey, String remoteIp) {
    validate(
        GenericCodeRedis.RATE_LIMIT_CATALOG_LIST + operationKey + ":" + remoteIp,
        appProperties.getSecurity().getRateLimit().getCatalogList());
  }

  private void validate(String key, AppProperties.Policy policy) {
    long current = tokenSessionService.readRateLimit(key);
    if (current >= policy.getMaxAttempts()) {
      throw new RateLimitExceededException(GenericCodeRedis.RATE_LIMIT_EXCEEDED);
    }
    tokenSessionService.registerRateLimit(key, policy.getWindow());
  }
}
