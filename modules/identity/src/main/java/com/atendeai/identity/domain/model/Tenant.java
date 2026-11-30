package com.atendeai.identity.domain.model;

import com.atendeai.shared.TenantId;

public final class Tenant {

  private final TenantId id;
  private final String name;

  private Tenant(TenantId id, String name) {
    this.id = id;
    this.name = name;
  }

  public static Tenant open(String name) {
    String trimmed = name == null ? "" : name.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException("nome do tenant ausente");
    }
    return new Tenant(TenantId.generate(), trimmed);
  }

  public TenantId id() {
    return id;
  }

  public TenantId tenantId() {
    return id;
  }

  public String name() {
    return name;
  }
}
