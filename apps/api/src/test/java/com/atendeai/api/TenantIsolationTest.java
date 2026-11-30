package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.awaitility.Awaitility.await;

import com.atendeai.identity.adapters.out.persistence.JdbcTenantSession;
import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.shared.TenantId;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class TenantIsolationTest {

  @Autowired
  private RegisterTenant registerTenant;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private PlatformTransactionManager transactions;

  @Test
  void oneTenantCannotSeeAnother() {
    TenantId first = registerTenant.register("Padaria A");
    TenantId second = registerTenant.register("Padaria B");

    assertThat(visibleNames(first)).containsExactly("Padaria A");
    assertThat(visibleNames(second)).containsExactly("Padaria B");
  }

  @Test
  void sessionCannotInsertARowForAnotherTenant() {
    TenantId tenantId = registerTenant.register("Dona");
    UUID other = UUID.randomUUID();

    assertThatThrownBy(
            () ->
                inSession(
                    tenantId,
                    () ->
                        jdbc.update(
                            "insert into identity_tenant (id, tenant_id, name) values (?, ?, ?)",
                            other,
                            other,
                            "Intruso")))
        .isInstanceOf(DataAccessException.class);
  }

  @Test
  void eventRegistryHasNoTenantColumnAndStoresThePayload() {
    TenantId tenantId = registerTenant.register("Outbox");

    List<String> columns =
        jdbc.queryForList(
            "select column_name from information_schema.columns where table_schema = 'public' and table_name = 'event_publication'",
            String.class);
    assertThat(columns).doesNotContain("tenant_id").contains("serialized_event", "completion_date");

    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(
            () -> {
              Boolean completed =
                  jdbc.queryForObject(
                      "select completion_date is not null from event_publication where serialized_event like ?",
                      Boolean.class,
                      "%" + tenantId.value() + "%");
              assertThat(completed).isTrue();
            });

    Boolean bypass =
        jdbc.queryForObject(
            "select rolsuper or rolbypassrls from pg_roles where rolname = ?",
            Boolean.class,
            JdbcTenantSession.APPLICATION_ROLE);
    assertThat(bypass).isFalse();
  }

  @Test
  void publicationRollsBackWithTheTenant() {
    TransactionTemplate outer = new TransactionTemplate(transactions);
    TenantId[] created = new TenantId[1];

    outer.executeWithoutResult(
        status -> {
          created[0] = registerTenant.register("Nao persiste");
          status.setRollbackOnly();
        });

    assertThat(visibleNames(created[0])).isEmpty();
    Integer events =
        jdbc.queryForObject(
            "select count(*) from event_publication where serialized_event like ?",
            Integer.class,
            "%" + created[0].value() + "%");
    assertThat(events).isZero();
  }

  private List<String> visibleNames(TenantId tenantId) {
    return inSession(tenantId, () -> jdbc.queryForList("select name from identity_tenant", String.class));
  }

  private <T> T inSession(TenantId tenantId, java.util.function.Supplier<T> query) {
    return new TransactionTemplate(transactions)
        .execute(
            status -> {
              jdbc.execute("SET LOCAL ROLE " + JdbcTenantSession.APPLICATION_ROLE);
              jdbc.queryForObject(
                  "select set_config('app.tenant_id', ?, true)",
                  String.class,
                  tenantId.value().toString());
              return query.get();
            });
  }
}
