package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.adapters.in.http.AuthController;
import com.atendeai.identity.adapters.out.persistence.JdbcTenantSession;
import com.atendeai.identity.application.port.out.AccessTokenReader;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SignupLoginTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private PlatformTransactionManager transactions;

  @Autowired
  private AccessTokenReader tokens;

  @Test
  void signupAndLoginStayInsideTheTenantAndNeverStoreThePassword() throws Exception {
    String emailA = "dona-" + UUID.randomUUID() + "@padaria.test";
    String emailB = "dono-" + UUID.randomUUID() + "@oficina.test";
    String password = "senha-forte";

    MvcResult created =
        mockMvc
            .perform(
                post(AuthController.SIGNUP)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body("Padaria A", emailA, password)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andReturn();
    UUID tenantA = UUID.fromString(json(created, "tenantId"));

    MvcResult createdB =
        mockMvc
            .perform(
                post(AuthController.SIGNUP)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body("Oficina B", emailB, password)))
            .andExpect(status().isCreated())
            .andReturn();
    UUID tenantB = UUID.fromString(json(createdB, "tenantId"));

    MvcResult login =
        mockMvc
            .perform(
                post(AuthController.LOGIN)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + emailA + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.password").doesNotExist())
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andReturn();
    String token = json(login, "accessToken");
    assertThat(tokens.read(token).tenantId()).isEqualTo(TenantId.of(tenantA));

    assertThat(emails(TenantId.of(tenantA))).containsExactly(emailA);
    assertThat(emails(TenantId.of(tenantB))).containsExactly(emailB);
    Integer withoutTenant =
        new TransactionTemplate(transactions)
            .execute(
                status -> {
                  jdbc.execute("SET LOCAL ROLE " + JdbcTenantSession.APPLICATION_ROLE);
                  return jdbc.queryForObject("select count(*) from identity_user", Integer.class);
                });
    assertThat(withoutTenant).isZero();
    String hash =
        inSession(
            TenantId.of(tenantA),
            () -> jdbc.queryForObject("select password_hash from identity_user", String.class));
    assertThat(hash).doesNotContain(password).startsWith("$2");

    mockMvc
        .perform(
            post(AuthController.SIGNUP)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("Copia", emailA, password)))
        .andExpect(status().isConflict());
    mockMvc
        .perform(
            post(AuthController.SIGNUP)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("Fraca", "fraca-" + UUID.randomUUID() + "@padaria.test", "curta")))
        .andExpect(status().isBadRequest());
    mockMvc
        .perform(
            post(AuthController.LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + emailA + "\",\"password\":\"senha-errada\"}"))
        .andExpect(status().isUnauthorized());
  }

  private List<String> emails(TenantId tenantId) {
    return inSession(tenantId, () -> jdbc.queryForList("select email from identity_user", String.class));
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

  private static String body(String name, String email, String password) {
    return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
  }

  private static String json(MvcResult result, String field) throws Exception {
    String content = result.getResponse().getContentAsString();
    String key = "\"" + field + "\":\"";
    int start = content.indexOf(key);
    if (start < 0) {
      throw new AssertionError(content);
    }
    start += key.length();
    return content.substring(start, content.indexOf('"', start));
  }
}
