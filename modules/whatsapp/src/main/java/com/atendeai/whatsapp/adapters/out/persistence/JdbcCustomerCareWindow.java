package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.CustomerCareWindow;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.domain.model.CustomerWindow;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcCustomerCareWindow implements CustomerCareWindow {

  private final JdbcTemplate jdbc;
  private final TenantSession session;

  public JdbcCustomerCareWindow(JdbcTemplate jdbc, TenantSession session) {
    this.jdbc = jdbc;
    this.session = session;
  }

  @Override
  public boolean open(TenantId tenantId, UUID conversationId) {
    AtomicBoolean open = new AtomicBoolean();
    session.open(
        tenantId,
        () ->
            jdbc.query(
                """
                select last_customer_message_at, now() as db_now
                  from whatsapp_conversation
                 where tenant_id = ? and id = ?
                """,
                rs -> {
                  OffsetDateTime last = rs.getObject("last_customer_message_at", OffsetDateTime.class);
                  OffsetDateTime now = rs.getObject("db_now", OffsetDateTime.class);
                  open.set(
                      CustomerWindow.open(
                          last == null ? null : last.toInstant(), now == null ? null : now.toInstant()));
                },
                tenantId.value(),
                conversationId));
    return open.get();
  }
}
