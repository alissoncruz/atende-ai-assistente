package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppWebhookController;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(
    properties = {
      "whatsapp.app-secret=test-app-secret",
      "whatsapp.verify-token=test-verify-token"
    })
class WhatsAppWebhookTest {

  private static final String SECRET = "test-app-secret";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private RegisterTenant registerTenant;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private PlatformTransactionManager transactions;

  @Test
  void verifiesTheChallengeAndRejectsTheWrongToken() throws Exception {
    mockMvc
        .perform(
            get(WhatsAppWebhookController.PATH)
                .param("hub.mode", "subscribe")
                .param("hub.verify_token", "test-verify-token")
                .param("hub.challenge", "12345"))
        .andExpect(status().isOk())
        .andExpect(content().string("12345"));

    mockMvc
        .perform(
            get(WhatsAppWebhookController.PATH)
                .param("hub.mode", "subscribe")
                .param("hub.verify_token", "outro")
                .param("hub.challenge", "12345"))
        .andExpect(status().isForbidden());
  }

  @Test
  void rejectsAnInvalidSignatureWithoutStoring() throws Exception {
    byte[] body = payload("PHONE_INVALID", "wamid.bad", "5511999990000", "oi");

    mockMvc
        .perform(
            post(WhatsAppWebhookController.PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header("X-Hub-Signature-256", "sha256=00")
                .content(body))
        .andExpect(status().isForbidden());

    Integer events =
        jdbc.queryForObject(
            "select count(*) from event_publication where serialized_event like ?",
            Integer.class,
            "%wamid.bad%");
    assertThat(events).isZero();
  }

  @Test
  void storesTheMessageForTheChannelTenantAndIgnoresADuplicate() throws Exception {
    String phone = "PHONE_A_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Canal A");
    connect(tenant, phone);
    byte[] body = payload(phone, "wamid.A1." + phone, "5511999991111", "Oi");

    postSigned(body);
    postSigned(body);

    assertThat(visibleBodies(tenant)).containsExactly("Oi");
    String messageId = "wamid.A1." + phone;
    awaitPublication(messageId);
    Integer events =
        jdbc.queryForObject(
            "select count(*) from event_publication where serialized_event like ?",
            Integer.class,
            "%" + messageId + "%");
    assertThat(events).isEqualTo(1);

    String otherPhone = "PHONE_B_" + UUID.randomUUID();
    TenantId other = registerTenant.register("Canal B");
    connect(other, otherPhone);
    assertThat(visibleBodies(other)).isEmpty();
    assertThat(visiblePhones(other)).containsExactly(otherPhone);
  }

  @Test
  void humanModeStoresWithoutANewEvent() throws Exception {
    String phone = "PHONE_H_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Canal Humano");
    connect(tenant, phone);
    postSigned(payload(phone, "wamid.H1." + phone, "5511888882222", "primeiro"));
    awaitPublication("wamid.H1." + phone);
    inSession(
        tenant,
        () ->
            jdbc.update(
                "update whatsapp_conversation set mode = 'human' where tenant_id = ?",
                tenant.value()));

    postSigned(payload(phone, "wamid.H2." + phone, "5511888882222", "segundo"));

    assertThat(visibleBodies(tenant)).containsExactlyInAnyOrder("primeiro", "segundo");
    Integer second =
        jdbc.queryForObject(
            "select count(*) from event_publication where serialized_event like ?",
            Integer.class,
            "%wamid.H2." + phone + "%");
    assertThat(second).isZero();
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

  private List<String> visibleBodies(TenantId tenantId) {
    return inSession(
        tenantId, () -> jdbc.queryForList("select body from whatsapp_message", String.class));
  }

  private List<String> visiblePhones(TenantId tenantId) {
    return inSession(
        tenantId,
        () -> jdbc.queryForList("select phone_number_id from whatsapp_channel", String.class));
  }

  private void inSession(TenantId tenantId, Runnable work) {
    inSession(
        tenantId,
        () -> {
          work.run();
          return null;
        });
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

  private void awaitPublication(String metaMessageId) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(
            () ->
                assertThat(
                        jdbc.queryForObject(
                            "select count(*) from event_publication where serialized_event like ?",
                            Integer.class,
                            "%" + metaMessageId + "%"))
                    .isEqualTo(1));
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
