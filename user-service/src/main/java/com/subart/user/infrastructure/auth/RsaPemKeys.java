package com.subart.user.infrastructure.auth;

import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.security.converter.RsaKeyConverters;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.RSAPublicKeySpec;

final class RsaPemKeys {

    private RsaPemKeys() {
    }

    // 개인키 하나만 받아 공개키를 계산해 서명 키를 만든다. openssl genpkey가 만드는 PKCS#8 키를 읽는다.
    static RSAKey signingKey(String pem) {
        String normalized = pem.replace("\\n", "\n").trim();
        RSAPrivateKey privateKey = RsaKeyConverters.pkcs8()
            .convert(new ByteArrayInputStream(normalized.getBytes(StandardCharsets.US_ASCII)));
        if (!(privateKey instanceof RSAPrivateCrtKey crt)) {
            throw new IllegalArgumentException("JWT 개인키에서 공개키를 계산할 수 없습니다.");
        }
        try {
            RSAPublicKey publicKey = (RSAPublicKey) KeyFactory.getInstance("RSA")
                .generatePublic(new RSAPublicKeySpec(crt.getModulus(), crt.getPublicExponent()));
            return new RSAKey.Builder(publicKey).privateKey(privateKey).build();
        } catch (GeneralSecurityException ex) {
            throw new IllegalArgumentException("JWT 개인키를 읽을 수 없습니다.", ex);
        }
    }
}
