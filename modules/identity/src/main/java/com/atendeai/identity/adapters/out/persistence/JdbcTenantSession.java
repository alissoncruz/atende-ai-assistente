package com.atendeai.identity.adapters.out.persistence;

import com.atendeai.identity.application.port.out.TenantSession;
import com.atendeai.shared.TenantId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class JdbcTenantSession implements TenantSession {

  public static final String APPLICATION_ROLE = "atendeai_app";

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;

  public JdbcTenantSession(JdbcTemplate jdbc, PlatformTransactionManager transactions) {
    this.jdbc = jdbc;
    this.transactions = new TransactionTemplate(transactions);
  }

  @Override
  public void open(TenantId tenantId, Runnable work) {
    transactions.executeWithoutResult(
        status -> {
          jdbc.execute("SET LOCAL ROLE " + APPLICATION_ROLE);
          jdbc.queryForObject(
              "select set_config('app.tenant_id', ?, true)",
              String.class,
              tenantId.value().toString());
          work.run();
        });
  }
}
