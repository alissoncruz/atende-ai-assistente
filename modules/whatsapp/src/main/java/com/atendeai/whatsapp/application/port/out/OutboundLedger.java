package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface OutboundLedger {

  boolean begin(TenantId tenantId, UUID conversationId, String outboundKey, String text);

  void markSent(TenantId tenantId, String outboundKey, String providerMessageId);

  void markFailed(TenantId tenantId, String outboundKey);
}
