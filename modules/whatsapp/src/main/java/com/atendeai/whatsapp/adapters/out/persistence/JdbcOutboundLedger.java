package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcOutboundLedger implements OutboundLedger {

  private final JdbcTemplate jdbc;
  private final TenantSession session;

  public JdbcOutboundLedger(JdbcTemplate jdbc, TenantSession session) {
    this.jdbc = jdbc;
    this.session = session;
  }

  @Override
  public boolean begin(TenantId tenantId, UUID conversationId, String outboundKey, String text) {
    AtomicBoolean send = new AtomicBoolean();
    session.open(
        tenantId,
        () -> {
          int inserted =
              jdbc.update(
                  """
                  insert into whatsapp_message
                    (id, tenant_id, conversation_id, meta_message_id, body, direction, delivery_status, outbound_key)
                  values (?, ?, ?, ?, ?, 'out', 'pending', ?)
                  on conflict (tenant_id, outbound_key) where outbound_key is not null do nothing
                  """,
                  UUID.randomUUID(),
                  tenantId.value(),
                  conversationId,
                  outboundKey,
                  text,
                  outboundKey);
          if (inserted == 1) {
            send.set(true);
            return;
          }
          String status =
              jdbc.queryForObject(
                  "select delivery_status from whatsapp_message where tenant_id = ? and outbound_key = ?",
                  String.class,
                  tenantId.value(),
                  outboundKey);
          send.set(!"sent".equals(status));
        });
    return send.get();
  }

  @Override
  public void markSent(TenantId tenantId, String outboundKey, String providerMessageId) {
    session.open(
        tenantId,
        () ->
            jdbc.update(
                """
                update whatsapp_message
                   set delivery_status = 'sent', provider_message_id = ?
                 where tenant_id = ? and outbound_key = ?
                """,
                providerMessageId,
                tenantId.value(),
                outboundKey));
  }

  @Override
  public void markFailed(TenantId tenantId, String outboundKey) {
    session.open(
        tenantId,
        () ->
            jdbc.update(
                """
                update whatsapp_message
                   set delivery_status = 'failed'
                 where tenant_id = ? and outbound_key = ? and delivery_status <> 'sent'
                """,
                tenantId.value(),
                outboundKey));
  }
}
