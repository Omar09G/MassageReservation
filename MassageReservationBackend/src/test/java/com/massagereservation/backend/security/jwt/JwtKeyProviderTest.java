package com.massagereservation.backend.security.jwt;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.exception.InvalidTokenException;
import java.io.IOException;
import java.nio.charset.Charset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;

@ExtendWith(MockitoExtension.class)
class JwtKeyProviderTest {

  @Mock private ResourceLoader resourceLoader;
  @Mock private Resource resource;

  private JwtKeyProvider keyProvider;
  private AppProperties appProperties;

  @BeforeEach
  void setUp() {
    appProperties = new AppProperties();
    keyProvider = new JwtKeyProvider(appProperties, resourceLoader);
  }

  @Test
  void accessPrivateKey_withoutPath_throwsInvalidToken() {
    appProperties.getSecurity().getJwt().setAccessPrivateKeyPath("");

    assertThatThrownBy(() -> keyProvider.accessPrivateKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("private key");
  }

  @Test
  void accessPublicKey_withoutPath_throwsInvalidToken() {
    appProperties.getSecurity().getJwt().setAccessPublicKeyPath("");

    assertThatThrownBy(() -> keyProvider.accessPublicKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("public key");
  }

  @Test
  void refreshPrivateKey_withoutPath_throwsInvalidToken() {
    appProperties.getSecurity().getJwt().setRefreshPrivateKeyPath("");

    assertThatThrownBy(() -> keyProvider.refreshPrivateKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("refresh private key");
  }

  @Test
  void refreshPublicKey_withoutPath_throwsInvalidToken() {
    appProperties.getSecurity().getJwt().setRefreshPublicKeyPath("");

    assertThatThrownBy(() -> keyProvider.refreshPublicKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("refresh public key");
  }

  @Test
  void loadPrivateKey_unreadableResource_throwsInvalidToken() throws Exception {
    appProperties.getSecurity().getJwt().setAccessPrivateKeyPath("classpath:keys/jwt-private.pem");
    when(resourceLoader.getResource(anyString())).thenReturn(resource);
    when(resource.getContentAsString(any(Charset.class))).thenThrow(new IOException("boom"));

    assertThatThrownBy(() -> keyProvider.accessPrivateKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("load");
  }

  @Test
  void loadPublicKey_unreadableResource_throwsInvalidToken() throws Exception {
    appProperties.getSecurity().getJwt().setAccessPublicKeyPath("classpath:keys/jwt-public.pem");
    when(resourceLoader.getResource(anyString())).thenReturn(resource);
    when(resource.getContentAsString(any(Charset.class))).thenThrow(new IOException("boom"));

    assertThatThrownBy(() -> keyProvider.accessPublicKey())
        .isInstanceOf(InvalidTokenException.class)
        .hasMessageContaining("load");
  }
}
