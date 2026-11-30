package com.atendeai.identity.application.port.in;

import com.atendeai.shared.TenantId;

public interface RegisterTenant {

  TenantId register(String name);
}
