package com.atendeai.identity.domain.model;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public final class AccountOwner {

  public static final String ROLE = "owner";

  private final UUID id;
  private final TenantId tenantId;
  private final EmailAddress email;
  private final PasswordHash passwordHash;
  private final String role;

  private AccountOwner(
      UUID id, TenantId tenantId, EmailAddress email, PasswordHash passwordHash, String role) {
    this.id = id;
    this.tenantId = tenantId;
    this.email = email;
    this.passwordHash = passwordHash;
    this.role = role;
  }

  public static AccountOwner open(TenantId tenantId, EmailAddress email, PasswordHash passwordHash) {
    if (tenantId == null || email == null || passwordHash == null) {
      throw new IllegalArgumentException("dono incompleto");
    }
    return new AccountOwner(UUID.randomUUID(), tenantId, email, passwordHash, ROLE);
  }

  public UUID id() {
    return id;
  }

  public TenantId tenantId() {
    return tenantId;
  }

  public EmailAddress email() {
    return email;
  }

  public PasswordHash passwordHash() {
    return passwordHash;
  }

  public String role() {
    return role;
  }
}
