package com.atendeai.api.metrics;

import com.atendeai.ai.ModelMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class MicrometerModelMetrics implements ModelMetrics {

  private final MeterRegistry registry;

  public MicrometerModelMetrics(MeterRegistry registry) {
    this.registry = registry;
  }

  @Override
  public void record(UUID tenantId, long nanos) {
    registry.timer("ai.model.latency", "tenant_id", tenantId.toString()).record(nanos, TimeUnit.NANOSECONDS);
  }
}
