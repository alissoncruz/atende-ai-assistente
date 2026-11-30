package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface OutboundLedger {

  enum Claim {
    SEND,
    ALREADY_ACCEPTED,
    DONE
  }

  Claim begin(TenantId tenantId, UUID conversationId, String outboundKey, String text);

  void remember(TenantId tenantId, String outboundKey, String providerMessageId);

  void markSent(TenantId tenantId, String outboundKey, String providerMessageId);

  void markFailed(TenantId tenantId, String outboundKey);
}
