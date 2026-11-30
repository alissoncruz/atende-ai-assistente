package com.atendeai.identity.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface AccessTokenReader {

  AuthenticatedOwner read(String token);

  record AuthenticatedOwner(UUID userId, TenantId tenantId) {}
}
