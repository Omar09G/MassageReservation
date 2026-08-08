package com.massagereservation.backend.service.auth;

import com.massagereservation.backend.dto.request.ChangePasswordRequest;
import com.massagereservation.backend.dto.request.LoginRequest;
import com.massagereservation.backend.dto.request.RefreshTokenRequest;
import com.massagereservation.backend.dto.request.RegisterRequest;
import com.massagereservation.backend.dto.response.LoginResponse;

public interface AuthService {

    LoginResponse register(RegisterRequest request, String traceId, String remoteIp);

    LoginResponse login(LoginRequest request, String traceId, String remoteIp);

    LoginResponse refresh(RefreshTokenRequest request, String traceId, String remoteIp);

    void logout(String bearerToken, String traceId);

    void changePassword(Long userId, ChangePasswordRequest request, String traceId);
}
