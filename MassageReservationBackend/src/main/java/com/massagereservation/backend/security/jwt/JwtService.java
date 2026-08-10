package com.massagereservation.backend.security.jwt;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.enums.TokenType;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import com.massagereservation.backend.util.GenericMessageCodeError;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.proc.SecurityContext;
import java.time.Clock;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

  private final AppProperties appProperties;
  private final Clock clock;
  private final JwtEncoder accessEncoder;
  private final JwtEncoder refreshEncoder;
  private final JwtDecoder accessDecoder;
  private final JwtDecoder refreshDecoder;

  public JwtService(AppProperties appProperties, Clock clock, JwtKeyProvider jwtKeyProvider) {
    this.appProperties = appProperties;
    this.clock = clock;
    this.accessEncoder =
        new NimbusJwtEncoder(
            jwkSource(jwtKeyProvider.accessPublicKey(), jwtKeyProvider.accessPrivateKey()));
    this.refreshEncoder =
        new NimbusJwtEncoder(
            jwkSource(jwtKeyProvider.refreshPublicKey(), jwtKeyProvider.refreshPrivateKey()));
    this.accessDecoder = NimbusJwtDecoder.withPublicKey(jwtKeyProvider.accessPublicKey()).build();
    this.refreshDecoder = NimbusJwtDecoder.withPublicKey(jwtKeyProvider.refreshPublicKey()).build();
  }

  public String generateAccessToken(AuthenticatedUser user) {
    return encodeToken(
        user,
        TokenType.ACCESS,
        appProperties.getSecurity().getJwt().getAccessTokenExpiration(),
        accessEncoder);
  }

  public String generateRefreshToken(AuthenticatedUser user) {
    return encodeToken(
        user,
        TokenType.REFRESH,
        appProperties.getSecurity().getJwt().getRefreshTokenExpiration(),
        refreshEncoder);
  }

  public JwtClaims parseAccessToken(String token) {
    return toClaims(decode(token, accessDecoder), TokenType.ACCESS);
  }

  public JwtClaims parseRefreshToken(String token) {
    return toClaims(decode(token, refreshDecoder), TokenType.REFRESH);
  }

  private String encodeToken(
      AuthenticatedUser user,
      TokenType tokenType,
      java.time.Duration duration,
      JwtEncoder encoder) {
    Instant issuedAt = Instant.now(clock);
    Instant expiresAt = issuedAt.plus(duration);
    JwtClaimsSet claimsSet =
        JwtClaimsSet.builder()
            .issuer(appProperties.getSecurity().getJwt().getIssuer())
            .subject(String.valueOf(user.userId()))
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .id(UUID.randomUUID().toString())
            .claim("email", user.email())
            .claim("userType", user.userType())
            .claim("roles", user.roles())
            .claim("permissions", user.permissions())
            .claim("sessionId", user.sessionId())
            .claim("tokenType", tokenType.name())
            .build();
    return encoder.encode(JwtEncoderParameters.from(claimsSet)).getTokenValue();
  }

  private Jwt decode(String token, JwtDecoder decoder) {
    try {
      return decoder.decode(token);
    } catch (Exception ex) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_SESSION_EXPIRED);
    }
  }

  private JwtClaims toClaims(Jwt jwt, TokenType expectedType) {
    String tokenTypeValue = jwt.getClaimAsString("tokenType");
    if (!expectedType.name().equals(tokenTypeValue)) {
      throw new InvalidTokenException(GenericMessageCodeError.JWT_INVALID_TOKEN_TYPE);
    }
    return JwtClaims.builder()
        .tokenId(jwt.getId())
        .userId(Long.valueOf(jwt.getSubject()))
        .email(jwt.getClaimAsString("email"))
        .userType(jwt.getClaimAsString("userType"))
        .sessionId(jwt.getClaimAsString("sessionId"))
        .tokenType(expectedType)
        .roles(Set.copyOf(jwt.getClaimAsStringList("roles")))
        .permissions(Set.copyOf(jwt.getClaimAsStringList("permissions")))
        .issuedAt(jwt.getIssuedAt())
        .expiresAt(jwt.getExpiresAt())
        .build();
  }

  private ImmutableJWKSet<SecurityContext> jwkSource(
      java.security.interfaces.RSAPublicKey publicKey,
      java.security.interfaces.RSAPrivateKey privateKey) {
    JWK jwk = new RSAKey.Builder(publicKey).privateKey(privateKey).build();
    return new ImmutableJWKSet<>(new JWKSet(jwk));
  }
}
