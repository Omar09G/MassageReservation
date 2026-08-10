package com.massagereservation.backend.security.jwt;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.util.Base64;
import java.util.Objects;

import org.springframework.lang.NonNull;
import com.massagereservation.backend.config.AppProperties;
import com.massagereservation.backend.exception.InvalidTokenException;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class JwtKeyProvider {

    private final AppProperties appProperties;
    private final ResourceLoader resourceLoader;

    public RSAPrivateKey accessPrivateKey() {
        String path = appProperties.getSecurity().getJwt().getAccessPrivateKeyPath();
        if (path == null || path.isEmpty()) {
            throw new InvalidTokenException("La ruta de la llave privada de acceso no está configurada");
        }
        return (RSAPrivateKey) loadPrivateKey(path);
    }

    public RSAPublicKey accessPublicKey() {
        String path = appProperties.getSecurity().getJwt().getAccessPublicKeyPath();
        if (path == null || path.isEmpty()) {
            throw new InvalidTokenException("La ruta de la llave pública de acceso no está configurada");
        }
        return (RSAPublicKey) loadPublicKey(path);
    }

    public RSAPrivateKey refreshPrivateKey() {
        String path = appProperties.getSecurity().getJwt().getRefreshPrivateKeyPath();
        if (path == null || path.isEmpty()) {
            throw new InvalidTokenException("La ruta de la llave privada de refresco no está configurada");
        }
        return (RSAPrivateKey) loadPrivateKey(path);
    }

    public RSAPublicKey refreshPublicKey() {
        String path = appProperties.getSecurity().getJwt().getRefreshPublicKeyPath();
        if (path == null || path.isEmpty()) {
            throw new InvalidTokenException("La ruta de la llave pública de refresco no está configurada");
        }
        return (RSAPublicKey) loadPublicKey(path);
    }

    private PrivateKey loadPrivateKey(@NonNull String location) {
        try {
            String content = resourceLoader.getResource(location).getContentAsString(Objects.requireNonNull(StandardCharsets.UTF_8));
            String normalized = normalizePem(content, "PRIVATE KEY");
            byte[] decoded = Base64.getDecoder().decode(normalized);
            return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
        } catch (IOException | GeneralSecurityException ex) {
            throw new InvalidTokenException("No fue posible cargar la llave privada JWT");
        }
    }

    private PublicKey loadPublicKey(@NonNull String location) {
        try {
            String content = resourceLoader.getResource(location).getContentAsString(Objects.requireNonNull(StandardCharsets.UTF_8));
            String normalized = normalizePem(content, "PUBLIC KEY");
            byte[] decoded = Base64.getDecoder().decode(normalized);
            return KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
        } catch (IOException | GeneralSecurityException ex) {
            throw new InvalidTokenException("No fue posible cargar la llave pública JWT");
        }
    }

    private String normalizePem(String content, String type) {
        return content
            .replace("-----BEGIN " + type + "-----", "")
            .replace("-----END " + type + "-----", "")
            .replaceAll("\\s", "");
    }
}
