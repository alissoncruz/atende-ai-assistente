package com.atendeai.identity.adapters.out.security;

import com.atendeai.identity.application.port.out.AccessTokenIssuer;
import com.atendeai.identity.application.port.out.AccessTokenReader;
import com.atendeai.identity.domain.InvalidAccessToken;
import com.atendeai.shared.TenantId;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class HmacAccessTokens implements AccessTokenIssuer, AccessTokenReader {

  private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
  private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
  private static final Duration MAXIMUM = Duration.ofHours(24);

  private final byte[] secret;
  private final Duration ttl;
  private final Clock clock;

  public HmacAccessTokens(String secret, Duration ttl) {
    this(secret, ttl, Clock.systemUTC());
  }

  public HmacAccessTokens(String secret, Duration ttl, Clock clock) {
    if (secret == null || secret.length() < 32) {
      throw new IllegalStateException("JWT_SECRET ausente");
    }
    if (ttl == null || ttl.isZero() || ttl.isNegative() || ttl.compareTo(MAXIMUM) > 0) {
      throw new IllegalArgumentException("validade do token invalida");
    }
    if (clock == null) {
      throw new IllegalArgumentException("relogio ausente");
    }
    this.secret = secret.getBytes(StandardCharsets.UTF_8);
    this.ttl = ttl;
    this.clock = clock;
  }

  @Override
  public IssuedAccessToken issue(UUID userId, TenantId tenantId) {
    if (userId == null || tenantId == null) {
      throw new IllegalArgumentException("token incompleto");
    }
    long exp = clock.instant().plus(ttl).getEpochSecond();
    String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
    String payload =
        encode(
            "{\"sub\":\""
                + userId
                + "\",\"tenant_id\":\""
                + tenantId.value()
                + "\",\"exp\":"
                + exp
                + "}");
    String body = header + "." + payload;
    return new IssuedAccessToken(body + "." + encode(sign(body)), ttl.toSeconds());
  }

  @Override
  public AuthenticatedOwner read(String token) {
    if (token == null || token.isBlank()) {
      throw new InvalidAccessToken();
    }
    String[] parts = token.split("\\.");
    if (parts.length != 3) {
      throw new InvalidAccessToken();
    }
    byte[] actual;
    try {
      actual = DECODER.decode(parts[2]);
    } catch (IllegalArgumentException exception) {
      throw new InvalidAccessToken();
    }
    if (!MessageDigest.isEqual(sign(parts[0] + "." + parts[1]), actual)) {
      throw new InvalidAccessToken();
    }
    String json = decode(parts[1]);
    UUID userId = uuidClaim(json, "sub");
    UUID tenantId = uuidClaim(json, "tenant_id");
    long exp = longClaim(json, "exp");
    if (clock.instant().getEpochSecond() >= exp) {
      throw new InvalidAccessToken();
    }
    return new AuthenticatedOwner(userId, TenantId.of(tenantId));
  }

  private byte[] sign(String content) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secret, "HmacSHA256"));
      return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
    } catch (GeneralSecurityException exception) {
      throw new IllegalStateException("assinatura do token falhou");
    }
  }

  private static String encode(String value) {
    return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
  }

  private static String encode(byte[] value) {
    return ENCODER.encodeToString(value);
  }

  private static String decode(String value) {
    try {
      return new String(DECODER.decode(value), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException exception) {
      throw new InvalidAccessToken();
    }
  }

  private static UUID uuidClaim(String json, String name) {
    String key = "\"" + name + "\":\"";
    int start = json.indexOf(key);
    if (start < 0) {
      throw new InvalidAccessToken();
    }
    start += key.length();
    int end = json.indexOf('"', start);
    if (end < 0) {
      throw new InvalidAccessToken();
    }
    try {
      return UUID.fromString(json.substring(start, end));
    } catch (IllegalArgumentException exception) {
      throw new InvalidAccessToken();
    }
  }

  private static long longClaim(String json, String name) {
    String key = "\"" + name + "\":";
    int start = json.indexOf(key);
    if (start < 0) {
      throw new InvalidAccessToken();
    }
    start += key.length();
    int end = start;
    while (end < json.length() && Character.isDigit(json.charAt(end))) {
      end++;
    }
    if (end == start) {
      throw new InvalidAccessToken();
    }
    return Long.parseLong(json.substring(start, end));
  }
}
