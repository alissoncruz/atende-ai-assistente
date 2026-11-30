package com.atendeai.identity.domain.event;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public record TenantRegistered(UUID tenantId) {

  public TenantRegistered {
    if (tenantId == null) {
      throw new IllegalArgumentException("tenant id ausente");
    }
  }

  public static TenantRegistered of(TenantId tenantId) {
    return new TenantRegistered(tenantId.value());
  }
}
