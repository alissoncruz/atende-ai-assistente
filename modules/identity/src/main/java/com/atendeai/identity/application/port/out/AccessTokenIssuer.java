package com.atendeai.identity.application.port.out;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public interface AccessTokenIssuer {

  IssuedAccessToken issue(UUID userId, TenantId tenantId);

  record IssuedAccessToken(String value, long expiresInSeconds) {}
}
