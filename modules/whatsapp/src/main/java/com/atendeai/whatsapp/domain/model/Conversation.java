package com.atendeai.whatsapp.domain.model;

import com.atendeai.shared.TenantId;
import java.util.UUID;

public final class Conversation {

  private final UUID id;
  private final TenantId tenantId;
  private final String customerWaId;
  private final AttendanceMode mode;

  private Conversation(UUID id, TenantId tenantId, String customerWaId, AttendanceMode mode) {
    this.id = id;
    this.tenantId = tenantId;
    this.customerWaId = customerWaId;
    this.mode = mode;
  }

  public static Conversation start(TenantId tenantId, String customerWaId) {
    if (tenantId == null || customerWaId == null || customerWaId.isBlank()) {
      throw new IllegalArgumentException("conversa incompleta");
    }
    return new Conversation(UUID.randomUUID(), tenantId, customerWaId.trim(), AttendanceMode.BOT);
  }

  public static Conversation restore(
      UUID id, TenantId tenantId, String customerWaId, AttendanceMode mode) {
    if (id == null || tenantId == null || mode == null || customerWaId == null || customerWaId.isBlank()) {
      throw new IllegalArgumentException("conversa incompleta");
    }
    return new Conversation(id, tenantId, customerWaId, mode);
  }

  public boolean notifiesBot() {
    return mode == AttendanceMode.BOT;
  }

  public Conversation withMode(AttendanceMode mode) {
    if (mode == null) {
      throw new IllegalArgumentException("modo de atendimento ausente");
    }
    return new Conversation(id, tenantId, customerWaId, mode);
  }

  public UUID id() {
    return id;
  }

  public TenantId tenantId() {
    return tenantId;
  }

  public String customerWaId() {
    return customerWaId;
  }

  public AttendanceMode mode() {
    return mode;
  }
}
