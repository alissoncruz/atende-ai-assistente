package com.atendeai.identity.adapters.out.persistence;

import com.atendeai.identity.application.port.out.TenantStore;
import com.atendeai.identity.domain.model.Tenant;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcTenantStore implements TenantStore {

  private final JdbcTemplate jdbc;

  public JdbcTenantStore(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void save(Tenant tenant) {
    jdbc.update(
        "insert into identity_tenant (id, tenant_id, name) values (?, ?, ?)",
        tenant.id().value(),
        tenant.tenantId().value(),
        tenant.name());
  }
}
