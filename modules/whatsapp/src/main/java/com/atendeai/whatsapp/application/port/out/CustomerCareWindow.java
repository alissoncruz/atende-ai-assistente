package com.atendeai.whatsapp.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface CustomerCareWindow {

  boolean open(TenantId tenantId, UUID conversationId);
}
