package com.massagereservation.backend.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.enums.TokenType;
import com.massagereservation.backend.exception.InvalidTokenException;
import com.massagereservation.backend.security.service.AuthenticatedUser;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

  @Mock private JwtKeyProvider jwtKeyProvider;

  private static RSAPublicKey publicKey;
  private static RSAPrivateKey privateKey;

  private JwtService service;
  private AppProperties appProperties;

  @BeforeAll
  static void generateKeys() throws Exception {
    KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
    generator.initialize(2048);
    KeyPair pair = generator.generateKeyPair();
    publicKey = (RSAPublicKey) pair.getPublic();
    privateKey = (RSAPrivateKey) pair.getPrivate();
  }

  @BeforeEach
  void setUp() {
    when(jwtKeyProvider.accessPublicKey()).thenReturn(publicKey);
    when(jwtKeyProvider.accessPrivateKey()).thenReturn(privateKey);
    when(jwtKeyProvider.refreshPublicKey()).thenReturn(publicKey);
    when(jwtKeyProvider.refreshPrivateKey()).thenReturn(privateKey);

    appProperties = new AppProperties();
    service = new JwtService(appProperties, Clock.systemUTC(), jwtKeyProvider);
  }

  @Test
  void generateAccessToken_thenParse_returnsClaims() {
    AuthenticatedUser user = principal();

    String token = service.generateAccessToken(user);
    JwtClaims claims = service.parseAccessToken(token);

    assertThat(token).isNotBlank();
    assertThat(claims.tokenType()).isEqualTo(TokenType.ACCESS);
    assertThat(claims.userId()).isEqualTo(10L);
    assertThat(claims.email()).isEqualTo("user10@mail.com");
    assertThat(claims.sessionId()).isEqualTo("session-1");
    assertThat(claims.roles()).contains("ROLE_CUSTOMER");
    assertThat(claims.permissions()).contains("PERM_X");
    assertThat(claims.issuedAt()).isNotNull();
    assertThat(claims.expiresAt())
        .isEqualTo(
            claims
                .issuedAt()
                .plus(appProperties.getSecurity().getJwt().getAccessTokenExpiration()));
  }

  @Test
  void generateRefreshToken_thenParse_returnsClaims() {
    AuthenticatedUser user = principal();

    String token = service.generateRefreshToken(user);
    JwtClaims claims = service.parseRefreshToken(token);

    assertThat(claims.tokenType()).isEqualTo(TokenType.REFRESH);
    assertThat(claims.userId()).isEqualTo(10L);
    assertThat(claims.expiresAt())
        .isEqualTo(
            claims
                .issuedAt()
                .plus(appProperties.getSecurity().getJwt().getRefreshTokenExpiration()));
  }

  @Test
  void parseAccessToken_withRefreshTokenType_throwsInvalidToken() {
    String refresh = service.generateRefreshToken(principal());

    assertThatThrownBy(() -> service.parseAccessToken(refresh))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("token type");
  }

  @Test
  void parseRefreshToken_withAccessTokenType_throwsInvalidToken() {
    String access = service.generateAccessToken(principal());

    assertThatThrownBy(() -> service.parseRefreshToken(access))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("token type");
  }

  @Test
  void parseAccessToken_withGarbageToken_throwsInvalidToken() {
    assertThatThrownBy(() -> service.parseAccessToken("not-a-jwt"))
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("expired");
  }

  private AuthenticatedUser principal() {
    return AuthenticatedUser.builder()
        .userId(10L)
        .email("user10@mail.com")
        .userType("CUSTOMER")
        .sessionId("session-1")
        .roles(Set.of("ROLE_CUSTOMER"))
        .permissions(Set.of("PERM_X"))
        .enabled(true)
        .build();
  }
}
