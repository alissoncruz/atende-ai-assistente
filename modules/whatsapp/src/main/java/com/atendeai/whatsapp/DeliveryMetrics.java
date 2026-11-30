package com.atendeai.whatsapp;

import java.util.UUID;

public interface DeliveryMetrics {

  void received(UUID tenantId);

  void sent(UUID tenantId);

  void sendFailed(UUID tenantId);

  void handoff(UUID tenantId);
}
