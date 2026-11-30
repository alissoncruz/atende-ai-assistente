package com.atendeai.ai.application.port.out;

import com.atendeai.shared.TenantId;

public interface TenantSession {

  void open(TenantId tenantId, Runnable work);
}
