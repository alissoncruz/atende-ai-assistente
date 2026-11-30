package com.atendeai.whatsapp.adapters.in.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

class MetaSignatureTest {

  private static final String SECRET = "test-app-secret";
  private static final byte[] BODY = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);

  @Test
  void acceptsTheMatchingHeader() throws Exception {
    assertThat(MetaSignature.matches(BODY, signature(BODY, SECRET), SECRET)).isTrue();
  }

  @Test
  void rejectsATamperedBodyOrMissingSecret() throws Exception {
    byte[] other = "{\"ok\":false}".getBytes(StandardCharsets.UTF_8);

    assertThat(MetaSignature.matches(other, signature(BODY, SECRET), SECRET)).isFalse();
    assertThat(MetaSignature.matches(BODY, "sha256=00", SECRET)).isFalse();
    assertThat(MetaSignature.matches(BODY, null, SECRET)).isFalse();
    assertThat(MetaSignature.matches(BODY, signature(BODY, SECRET), " ")).isFalse();
  }

  private static String signature(byte[] body, String secret)
      throws NoSuchAlgorithmException, InvalidKeyException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
  }
}
