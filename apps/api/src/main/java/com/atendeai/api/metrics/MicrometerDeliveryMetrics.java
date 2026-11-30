package com.atendeai.api.metrics;

import com.atendeai.whatsapp.DeliveryMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class MicrometerDeliveryMetrics implements DeliveryMetrics {

  private final MeterRegistry registry;

  public MicrometerDeliveryMetrics(MeterRegistry registry) {
    this.registry = registry;
  }

  @Override
  public void received(UUID tenantId) {
    count("whatsapp.messages.received", tenantId);
  }

  @Override
  public void sent(UUID tenantId) {
    count("whatsapp.messages.sent", tenantId);
  }

  @Override
  public void sendFailed(UUID tenantId) {
    count("whatsapp.messages.send_errors", tenantId);
  }

  @Override
  public void handoff(UUID tenantId) {
    count("whatsapp.handoffs", tenantId);
  }

  private void count(String name, UUID tenantId) {
    registry.counter(name, "tenant_id", tenantId.toString()).increment();
  }
}
