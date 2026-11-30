package com.atendeai.api.web;

import com.atendeai.shared.AccessTokenReader;
import com.atendeai.shared.CurrentTenant;
import com.atendeai.shared.InvalidAccessToken;
import com.atendeai.shared.TenantId;
import java.util.function.Supplier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class AuthenticatedSession implements CurrentTenant {

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;

  public AuthenticatedSession(JdbcTemplate jdbc, PlatformTransactionManager transactions) {
    this.jdbc = jdbc;
    this.transactions = new TransactionTemplate(transactions);
  }

  public TenantId tenantId() {
    return require();
  }

  @Override
  public TenantId require() {
    return owner().tenantId();
  }

  public <T> T query(Supplier<T> work) {
    TenantId tenantId = tenantId();
    return transactions.execute(
        status -> {
          jdbc.execute("SET LOCAL ROLE atendeai_app");
          jdbc.queryForObject(
              "select set_config('app.tenant_id', ?, true)",
              String.class,
              tenantId.value().toString());
          return work.get();
        });
  }

  private static AccessTokenReader.AuthenticatedOwner owner() {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null
        || !(authentication.getPrincipal() instanceof AccessTokenReader.AuthenticatedOwner owner)) {
      throw new InvalidAccessToken();
    }
    return owner;
  }
}
