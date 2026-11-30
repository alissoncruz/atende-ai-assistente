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

  @Override
  public Optional<String> phoneNumberIdOf(TenantId tenantId) {
    String phone =
        session
            .transactions()
            .execute(
                status -> {
                  session.bindRole();
                  session
                      .jdbc()
                      .queryForObject(
                          "select set_config('app.tenant_id', ?, true)",
                          String.class,
                          tenantId.value().toString());
                  return session
                      .jdbc()
                      .query(
                          "select phone_number_id from whatsapp_channel where tenant_id = ? limit 1",
                          rs -> rs.next() ? rs.getString(1) : null,
                          tenantId.value());
                });
    return phone == null || phone.isBlank() ? Optional.empty() : Optional.of(phone);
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
