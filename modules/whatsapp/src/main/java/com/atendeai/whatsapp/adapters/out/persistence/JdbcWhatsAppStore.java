package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.domain.model.AttendanceMode;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.InboundText;
import com.atendeai.whatsapp.domain.model.StoredLine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcWhatsAppStore implements WhatsAppStore {

  private final JdbcTemplate jdbc;

  public JdbcWhatsAppStore(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public Optional<Conversation> findConversation(TenantId tenantId, String customerWaId) {
    return jdbc.query(
        "select id, customer_wa_id, mode from whatsapp_conversation where tenant_id = ? and customer_wa_id = ?",
        rs -> {
          if (!rs.next()) {
            return Optional.empty();
          }
          return Optional.of(
              Conversation.restore(
                  rs.getObject("id", UUID.class),
                  tenantId,
                  rs.getString("customer_wa_id"),
                  AttendanceMode.fromStored(rs.getString("mode"))));
        },
        tenantId.value(),
        customerWaId);
  }

  @Override
  public Optional<Conversation> findById(TenantId tenantId, UUID conversationId) {
    return jdbc.query(
        "select id, customer_wa_id, mode from whatsapp_conversation where tenant_id = ? and id = ?",
        rs -> {
          if (!rs.next()) {
            return Optional.empty();
          }
          return Optional.of(
              Conversation.restore(
                  rs.getObject("id", UUID.class),
                  tenantId,
                  rs.getString("customer_wa_id"),
                  AttendanceMode.fromStored(rs.getString("mode"))));
        },
        tenantId.value(),
        conversationId);
  }

  @Override
  public void updateMode(Conversation conversation) {
    jdbc.update(
        "update whatsapp_conversation set mode = ? where tenant_id = ? and id = ?",
        conversation.mode().stored(),
        conversation.tenantId().value(),
        conversation.id());
  }

  @Override
  public void saveConversation(Conversation conversation) {
    jdbc.update(
        "insert into whatsapp_conversation (id, tenant_id, customer_wa_id, mode) values (?, ?, ?, ?) on conflict (tenant_id, customer_wa_id) do nothing",
        conversation.id(),
        conversation.tenantId().value(),
        conversation.customerWaId(),
        conversation.mode().stored());
  }

  @Override
  public boolean insertMessage(TenantId tenantId, Conversation conversation, InboundText message) {
    int inserted =
        jdbc.update(
            "insert into whatsapp_message (id, tenant_id, conversation_id, meta_message_id, body) values (?, ?, ?, ?, ?) on conflict (tenant_id, meta_message_id) do nothing",
            UUID.randomUUID(),
            tenantId.value(),
            conversation.id(),
            message.metaMessageId(),
            message.text());
    return inserted == 1;
  }

  @Override
  public List<Conversation> list(TenantId tenantId) {
    return jdbc.query(
        "select id, customer_wa_id, mode from whatsapp_conversation where tenant_id = ? order by customer_wa_id",
        (rs, row) ->
            Conversation.restore(
                rs.getObject("id", UUID.class),
                tenantId,
                rs.getString("customer_wa_id"),
                AttendanceMode.fromStored(rs.getString("mode"))),
        tenantId.value());
  }

  @Override
  public List<StoredLine> history(TenantId tenantId, UUID conversationId) {
    return jdbc.query(
        """
        select direction, body
          from whatsapp_message
         where tenant_id = ? and conversation_id = ?
         order by created_at, id
        """,
        (rs, row) -> new StoredLine(rs.getString("direction"), rs.getString("body")),
        tenantId.value(),
        conversationId);
  }

  @Override
  public void noteCustomerMessage(TenantId tenantId, UUID conversationId) {
    jdbc.update(
        """
        update whatsapp_conversation
           set last_customer_message_at = now()
         where tenant_id = ? and id = ?
        """,
        tenantId.value(),
        conversationId);
  }
}
