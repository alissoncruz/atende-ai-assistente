package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcChannelDirectory implements ChannelDirectory {

  private final JdbcWhatsAppTenantSession session;

  public JdbcChannelDirectory(JdbcWhatsAppTenantSession session) {
    this.session = session;
  }

  @Override
  public Optional<TenantId> tenantOf(String phoneNumberId) {
    UUID found =
        session
            .transactions()
            .execute(
                status -> {
                  session.bindRole();
                  return lookup(phoneNumberId);
                });
    return found == null ? Optional.empty() : Optional.of(TenantId.of(found));
  }

  private UUID lookup(String phoneNumberId) {
    return session
        .jdbc()
        .query(
            "select whatsapp_resolve_tenant(?)",
            rs -> rs.next() ? rs.getObject(1, UUID.class) : null,
            phoneNumberId);
  }
}
