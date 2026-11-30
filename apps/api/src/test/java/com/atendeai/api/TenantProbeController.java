package com.atendeai.api;

import com.atendeai.api.web.AuthenticatedSession;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class TenantProbeController {

  private final AuthenticatedSession session;
  private final JdbcTemplate jdbc;

  TenantProbeController(AuthenticatedSession session, JdbcTemplate jdbc) {
    this.session = session;
    this.jdbc = jdbc;
  }

  @PostMapping("/api/probe")
  Map<String, Object> probe(@RequestBody(required = false) Map<String, String> body) {
    String setting =
        session.query(() -> jdbc.queryForObject("select current_setting('app.tenant_id', true)", String.class));
    Integer users = session.query(() -> jdbc.queryForObject("select count(*) from identity_user", Integer.class));
    String ignored = body == null || body.get("tenant_id") == null ? "" : body.get("tenant_id");
    return Map.of(
        "tenantId",
        session.tenantId().value().toString(),
        "setting",
        setting,
        "users",
        users,
        "ignoredBodyTenant",
        ignored);
  }
}
