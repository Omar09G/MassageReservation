package com.massagereservation.backend.service;

public interface RateLimitService {

  void checkLoginLimit(String email, String remoteIp);

  void checkRegisterLimit(String remoteIp);

  void checkRefreshLimit(Long userId, String remoteIp);

  void checkOperationLimit(String operationKey, String remoteIp);

  void checkCatalogListLimit(String operationKey, String remoteIp);
}
