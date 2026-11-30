package com.atendeai.shared;

import java.util.UUID;

public interface AccessTokenReader {

  AuthenticatedOwner read(String token);

  record AuthenticatedOwner(UUID userId, TenantId tenantId) {}
}
