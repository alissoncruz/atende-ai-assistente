package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class JdbcWhatsAppTenantSession implements TenantSession {

  static final String APPLICATION_ROLE = "atendeai_app";

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;

  public JdbcWhatsAppTenantSession(JdbcTemplate jdbc, PlatformTransactionManager transactions) {
    this.jdbc = jdbc;
    this.transactions = new TransactionTemplate(transactions);
  }

  @Override
  public void open(TenantId tenantId, Runnable work) {
    transactions.executeWithoutResult(
        status -> {
          bindRole();
          jdbc.queryForObject(
              "select set_config('app.tenant_id', ?, true)", String.class, tenantId.value().toString());
          work.run();
        });
  }

  void bindRole() {
    jdbc.execute("SET LOCAL ROLE " + APPLICATION_ROLE);
  }

  JdbcTemplate jdbc() {
    return jdbc;
  }

  TransactionTemplate transactions() {
    return transactions;
  }
}
