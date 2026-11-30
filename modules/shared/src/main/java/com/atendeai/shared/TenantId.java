package com.atendeai.shared;

import java.util.UUID;

public final class TenantId {

  private final UUID value;

  private TenantId(UUID value) {
    this.value = value;
  }

  public static TenantId of(UUID value) {
    if (value == null) {
      throw new IllegalArgumentException("tenant id ausente");
    }
    return new TenantId(value);
  }

  public static TenantId generate() {
    return new TenantId(UUID.randomUUID());
  }

  public UUID value() {
    return value;
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof TenantId tenantId && value.equals(tenantId.value);
  }

  @Override
  public int hashCode() {
    return value.hashCode();
  }

  @Override
  public String toString() {
    return value.toString();
  }
}
