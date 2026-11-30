package com.atendeai.api.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MicrometerDeliveryMetricsTest {

  @Test
  void sendAndHandoffAreCountedApartPerTenant() {
    SimpleMeterRegistry registry = new SimpleMeterRegistry();
    MicrometerDeliveryMetrics metrics = new MicrometerDeliveryMetrics(registry);
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    metrics.sent(first);
    metrics.handoff(first);
    metrics.sent(second);

    assertThat(count(registry, "whatsapp.messages.sent", first)).isEqualTo(1);
    assertThat(count(registry, "whatsapp.handoffs", first)).isEqualTo(1);
    assertThat(count(registry, "whatsapp.messages.sent", second)).isEqualTo(1);
    assertThat(count(registry, "whatsapp.handoffs", second)).isZero();
  }

  private static double count(SimpleMeterRegistry registry, String name, UUID tenantId) {
    var counter = registry.find(name).tag("tenant_id", tenantId.toString()).counter();
    return counter == null ? 0 : counter.count();
  }
}
