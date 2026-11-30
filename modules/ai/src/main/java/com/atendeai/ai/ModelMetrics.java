package com.atendeai.ai;

import java.util.UUID;

public interface ModelMetrics {

  void record(UUID tenantId, long nanos);
}
