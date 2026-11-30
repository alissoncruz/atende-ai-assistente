package com.atendeai.whatsapp.adapters.in.webhook;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class MetaSignature {

  private MetaSignature() {}

  public static boolean matches(byte[] body, String header, String secret) {
    if (body == null || header == null || secret == null || secret.isBlank() || !header.startsWith("sha256=")) {
      return false;
    }
    byte[] expected = ("sha256=" + hex(hmac(body, secret))).getBytes(StandardCharsets.UTF_8);
    return MessageDigest.isEqual(expected, header.getBytes(StandardCharsets.UTF_8));
  }

  private static byte[] hmac(byte[] body, String secret) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return mac.doFinal(body);
    } catch (NoSuchAlgorithmException | InvalidKeyException exception) {
      throw new IllegalStateException("hmac indisponivel");
    }
  }

  private static String hex(byte[] value) {
    return HexFormat.of().formatHex(value);
  }
}
