package com.massagereservation.backend.service.impl;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.exception.RateLimitExceededException;
import com.massagereservation.backend.security.service.TokenSessionService;
import com.massagereservation.backend.service.RateLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

    private final TokenSessionService tokenSessionService;
    private final AppProperties appProperties;

    @Override
    public void checkLoginLimit(String email, String remoteIp) {
        validate("rate:login:" + remoteIp, appProperties.getSecurity().getRateLimit().getLogin());
        validate("rate:login-user:" + email.toLowerCase(), appProperties.getSecurity().getRateLimit().getLogin());
    }

    @Override
    public void checkRegisterLimit(String remoteIp) {
        validate("rate:register:" + remoteIp, appProperties.getSecurity().getRateLimit().getRegister());
    }

    @Override
    public void checkRefreshLimit(Long userId, String remoteIp) {
        validate("rate:refresh:" + userId + ":" + remoteIp, appProperties.getSecurity().getRateLimit().getRefresh());
    }

    private void validate(String key, AppProperties.Policy policy) {
        long current = tokenSessionService.readRateLimit(key);
        if (current >= policy.getMaxAttempts()) {
            throw new RateLimitExceededException("Se alcanzó el límite permitido para esta operación");
        }
        tokenSessionService.registerRateLimit(key, policy.getWindow());
    }
}
