package com.atendeai.identity.adapters.out.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.atendeai.identity.domain.InvalidAccessToken;
import com.atendeai.shared.TenantId;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HmacAccessTokensTest {

  private static final String SECRET = "test-jwt-secret-with-32-bytes-min";

  @Test
  void roundTripsSubjectAndTenant() {
    Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    HmacAccessTokens tokens = new HmacAccessTokens(SECRET, Duration.ofMinutes(60), clock);
    UUID userId = UUID.randomUUID();
    TenantId tenantId = TenantId.generate();

    String token = tokens.issue(userId, tenantId).value();
    var owner = tokens.read(token);

    assertThat(owner.userId()).isEqualTo(userId);
    assertThat(owner.tenantId()).isEqualTo(tenantId);
    assertThat(token).doesNotContain(SECRET);
  }

  @Test
  void rejectsTamperedOrExpiredTokenAndShortSecret() {
    Clock issuedAt = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    HmacAccessTokens tokens = new HmacAccessTokens(SECRET, Duration.ofMinutes(60), issuedAt);
    String token = tokens.issue(UUID.randomUUID(), TenantId.generate()).value();
    String tampered = token.substring(0, token.length() - 2) + "aa";

    assertThatThrownBy(() -> tokens.read(tampered)).isInstanceOf(InvalidAccessToken.class);

    Clock later = Clock.fixed(issuedAt.instant().plus(Duration.ofHours(2)), ZoneOffset.UTC);
    HmacAccessTokens expired = new HmacAccessTokens(SECRET, Duration.ofMinutes(60), later);
    assertThatThrownBy(() -> expired.read(token)).isInstanceOf(InvalidAccessToken.class);
    assertThatThrownBy(() -> new HmacAccessTokens("curto", Duration.ofMinutes(60)))
        .isInstanceOf(IllegalStateException.class);
  }
}
