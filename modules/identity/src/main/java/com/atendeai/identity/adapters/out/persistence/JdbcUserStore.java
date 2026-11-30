package com.atendeai.identity.adapters.out.persistence;

import com.atendeai.identity.application.port.out.UserStore;
import com.atendeai.identity.domain.EmailAlreadyUsed;
import com.atendeai.identity.domain.model.AccountOwner;
import com.atendeai.identity.domain.model.EmailAddress;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class JdbcUserStore implements UserStore {

  private final JdbcTemplate jdbc;
  private final TransactionTemplate transactions;

  public JdbcUserStore(JdbcTemplate jdbc, PlatformTransactionManager transactions) {
    this.jdbc = jdbc;
    this.transactions = new TransactionTemplate(transactions);
  }

  @Override
  public void save(AccountOwner owner) {
    try {
      jdbc.update(
          "insert into identity_user (id, tenant_id, email, password_hash, role) values (?, ?, ?, ?, ?)",
          owner.id(),
          owner.tenantId().value(),
          owner.email().value(),
          owner.passwordHash().value(),
          owner.role());
    } catch (DuplicateKeyException exception) {
      throw new EmailAlreadyUsed();
    }
  }

  @Override
  public Optional<StoredCredentials> findByEmail(EmailAddress email) {
    return transactions.execute(
        status -> {
          jdbc.execute("SET LOCAL ROLE " + JdbcTenantSession.APPLICATION_ROLE);
          List<StoredCredentials> rows =
              jdbc.query(
                  "select id, tenant_id, password_hash from identity_user_by_email(?)",
                  (rs, row) ->
                      new StoredCredentials(
                          rs.getObject("id", UUID.class),
                          TenantId.of(rs.getObject("tenant_id", UUID.class)),
                          rs.getString("password_hash")),
                  email.value());
          return rows.stream().findFirst();
        });
  }
}
