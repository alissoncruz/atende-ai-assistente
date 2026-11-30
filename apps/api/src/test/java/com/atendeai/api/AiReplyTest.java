package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppWebhookController;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiReplyTest {

  private static final String SECRET = "test-app-secret";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private RegisterTenant registerTenant;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private PlatformTransactionManager transactions;

  @Autowired
  private FakeLanguageModel model;

  @BeforeEach
  void resetModel() {
    model.reset();
  }

  @Test
  void whatsappMessageBecomesAReplyUsingOnlyThatTenantsFaq() throws Exception {
    String phone = "PHONE_IA_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja IA");
    connect(tenant, phone);
    insertFaq(tenant, "horario", "9-18");
    TenantId other = registerTenant.register("Outra Loja");
    insertFaq(other, "segredo", "nao-mostrar");

    postSigned(payload(phone, "wamid.ia." + phone, "5511999990001", "qual o horario"));

    awaitText("resposta-fake");
    assertThat(model.called()).isTrue();
    assertThat(model.lastInstructions()).contains("9-18").doesNotContain("nao-mostrar");
    assertThat(visibleQuestions(other)).containsExactly("segredo");
    assertThat(visibleQuestions(tenant)).containsExactly("horario");
  }

  @Test
  void recentHistoryReachesOnlyThatTenantsModel() throws Exception {
    String phone = "HIST_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja Hist");
    connect(tenant, phone);
    String otherPhone = "HISTB_" + UUID.randomUUID();
    TenantId other = registerTenant.register("Loja Hist B");
    connect(other, otherPhone);

    postSigned(payload(phone, "wamid.h1." + phone, "5511888000001", "primeiro assunto"));
    await().atMost(Duration.ofSeconds(5)).until(model::called);
    model.reset();
    postSigned(payload(otherPhone, "wamid.h2." + otherPhone, "5511888000002", "segredo-alheio"));
    await().atMost(Duration.ofSeconds(5)).until(model::called);
    model.reset();
    postSigned(payload(phone, "wamid.h3." + phone, "5511888000001", "segundo assunto"));
    await().atMost(Duration.ofSeconds(5)).until(model::called);

    assertThat(model.lastUserText())
        .contains("primeiro assunto")
        .contains("segundo assunto")
        .doesNotContain("segredo-alheio");
  }

  @Test
  void handoffSkipsTheModelAndFailureUsesFallback() throws Exception {
    String phone = "PHONE_FB_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja Fallback");
    connect(tenant, phone);
    insertFallback(tenant, "Tente de novo.");

    postSigned(payload(phone, "wamid.hand." + phone, "5511999990002", "quero atendente"));
    awaitText("Vou chamar um atendente.");
    assertThat(model.called()).isFalse();

    model.reset();
    postSigned(payload(phone, "wamid.fail." + phone, "5511999990002", "FALHA no preco"));
    awaitText("Tente de novo.");
    assertThat(model.called()).isTrue();
  }

  private void insertFaq(TenantId tenantId, String question, String answer) {
    inSession(
        tenantId,
        () ->
            jdbc.update(
                "insert into ai_faq (id, tenant_id, question, answer) values (?, ?, ?, ?)",
                UUID.randomUUID(),
                tenantId.value(),
                question,
                answer));
  }

  private void insertFallback(TenantId tenantId, String text) {
    inSession(
        tenantId,
        () ->
            jdbc.update(
                "insert into ai_settings (tenant_id, fallback_text) values (?, ?)",
                tenantId.value(),
                text));
  }

  private void connect(TenantId tenantId, String phoneNumberId) {
    inSession(
        tenantId,
        () ->
            jdbc.update(
                "insert into whatsapp_channel (id, tenant_id, phone_number_id) values (?, ?, ?)",
                UUID.randomUUID(),
                tenantId.value(),
                phoneNumberId));
  }

  private java.util.List<String> visibleQuestions(TenantId tenantId) {
    return inSession(
        tenantId, () -> jdbc.queryForList("select question from ai_faq order by question", String.class));
  }

  private void awaitText(String text) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(
            () ->
                assertThat(
                        jdbc.queryForObject(
                            "select count(*) from event_publication where serialized_event like ?",
                            Integer.class,
                            "%" + text + "%"))
                    .isGreaterThan(0));
  }

  private void postSigned(byte[] body) throws Exception {
    mockMvc
        .perform(
            post(WhatsAppWebhookController.PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", signature(body))
                .content(body))
        .andExpect(status().isOk());
  }

  private <T> T inSession(TenantId tenantId, java.util.function.Supplier<T> work) {
    return new TransactionTemplate(transactions)
        .execute(
            status -> {
              jdbc.execute("SET LOCAL ROLE atendeai_app");
              jdbc.queryForObject(
                  "select set_config('app.tenant_id', ?, true)",
                  String.class,
                  tenantId.value().toString());
              return work.get();
            });
  }

  private void inSession(TenantId tenantId, Runnable work) {
    inSession(
        tenantId,
        () -> {
          work.run();
          return null;
        });
  }

  private static byte[] payload(String phoneNumberId, String messageId, String from, String text) {
    return """
        {"entry":[{"changes":[{"value":{"metadata":{"phone_number_id":"%s"},"messages":[{"from":"%s","id":"%s","type":"text","text":{"body":"%s"}}]}}]}]}
        """
        .formatted(phoneNumberId, from, messageId, text)
        .getBytes(StandardCharsets.UTF_8);
  }

  private static String signature(byte[] body) throws NoSuchAlgorithmException, InvalidKeyException {
    Mac mac = Mac.getInstance("HmacSHA256");
    mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
    return "sha256=" + HexFormat.of().formatHex(mac.doFinal(body));
  }
}
