package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.application.port.in.RegisterTenant;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppWebhookController;
import com.atendeai.whatsapp.ReplyRequested;
import com.atendeai.whatsapp.application.port.in.ReplyAsAttendant;
import com.atendeai.whatsapp.application.port.in.ReturnConversationToBot;
import com.atendeai.whatsapp.application.port.in.SendReply;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class WhatsAppSendTest {

  private static final String SECRET = "test-app-secret";
  private static final AtomicInteger FAILURES = new AtomicInteger();
  private static final AtomicInteger CALLS = new AtomicInteger();
  private static HttpServer server;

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

  @Autowired
  private SendReply sendReply;

  @Autowired
  private ReplyAsAttendant replyAsAttendant;

  @Autowired
  private ReturnConversationToBot returnConversationToBot;

  @DynamicPropertySource
  static void graph(DynamicPropertyRegistry registry) throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          exchange.getRequestBody().readAllBytes();
          if (!exchange.getRequestURI().getPath().endsWith("/messages")) {
            exchange.sendResponseHeaders(404, -1);
            return;
          }
          if (!"Bearer test-access-token".equals(exchange.getRequestHeaders().getFirst("Authorization"))) {
            exchange.sendResponseHeaders(401, -1);
            return;
          }
          CALLS.incrementAndGet();
          if (FAILURES.getAndDecrement() > 0) {
            exchange.sendResponseHeaders(500, -1);
            return;
          }
          byte[] body = "{\"messages\":[{\"id\":\"wamid.sent\"}]}".getBytes(StandardCharsets.UTF_8);
          exchange.getResponseHeaders().add("Content-Type", "application/json");
          exchange.sendResponseHeaders(200, body.length);
          exchange.getResponseBody().write(body);
          exchange.close();
        });
    server.start();
    registry.add("whatsapp.graph-base-url", () -> "http://127.0.0.1:" + server.getAddress().getPort());
    registry.add("whatsapp.access-token", () -> "test-access-token");
  }

  @AfterAll
  void stopServer() {
    if (server != null) {
      server.stop(0);
    }
  }

  @BeforeEach
  void reset() {
    FAILURES.set(0);
    CALLS.set(0);
    model.reset();
  }

  @Test
  void sendsTheReplyAndSkipsASecondDelivery() throws Exception {
    String phone = "SEND_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja Envio");
    connect(tenant, phone);
    postSigned(payload(phone, "wamid.in." + phone, "5511900000001", "qual o horario"));

    awaitStatus(tenant, "sent");
    assertThat(CALLS.get()).isEqualTo(1);
    assertThat(outboundBodies(tenant)).contains("resposta-fake");
    TenantId other = registerTenant.register("Outra");
    assertThat(outboundBodies(other)).isEmpty();

    int after = CALLS.get();
    sendReply.send(new ReplyRequested(tenant.value(), conversationId(tenant), "resposta-fake"));
    assertThat(CALLS.get()).isEqualTo(after);
  }

  @Test
  void retriesAFailedSendOnce() throws Exception {
    FAILURES.set(1);
    String phone = "RETRY_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja Retry");
    connect(tenant, phone);
    postSigned(payload(phone, "wamid.retry." + phone, "5511900000002", "qual o horario"));

    awaitStatus(tenant, "sent");
    assertThat(CALLS.get()).isGreaterThanOrEqualTo(2);
  }

  @Test
  void closedWindowDoesNotSendAndDoesNotBlockTheOtherTenant() throws Exception {
    String oldPhone = "OLD_" + UUID.randomUUID();
    TenantId oldTenant = registerTenant.register("Loja Velha");
    connect(oldTenant, oldPhone);
    postSigned(payload(oldPhone, "wamid.old." + oldPhone, "5511900000100", "oi"));
    awaitStatus(oldTenant, "sent");
    int callsAfterOld = CALLS.get();
    inSession(
        oldTenant,
        () ->
            jdbc.update(
                "update whatsapp_conversation set mode = 'human', last_customer_message_at = now() - interval '25 hours'"));
    assertThatThrownBy(() -> replyAsAttendant.reply(oldTenant, conversationId(oldTenant), "tarde demais"))
        .isInstanceOf(IllegalStateException.class)
        .hasMessage("fora_da_janela");
    assertThat(CALLS.get()).isEqualTo(callsAfterOld);

    String freshPhone = "NEW_" + UUID.randomUUID();
    TenantId freshTenant = registerTenant.register("Loja Nova");
    connect(freshTenant, freshPhone);
    postSigned(payload(freshPhone, "wamid.new." + freshPhone, "5511900000101", "oi"));
    awaitStatus(freshTenant, "sent");
    assertThat(CALLS.get()).isGreaterThan(callsAfterOld);
  }

  @Test
  void handoffRoundTripStopsAndRestoresTheModel() throws Exception {
    String phone = "HAND_" + UUID.randomUUID();
    TenantId tenant = registerTenant.register("Loja Handoff");
    connect(tenant, phone);
    postSigned(payload(phone, "wamid.bot." + phone, "5511900000003", "oi"));
    awaitStatus(tenant, "sent");
    model.reset();

    postSigned(payload(phone, "wamid.human." + phone, "5511900000003", "quero atendente"));
    awaitText("Vou chamar um atendente.");
    assertThat(model.called()).isFalse();
    assertThat(mode(tenant)).isEqualTo("human");
    awaitEvent("ConversationTransferred");

    int calls = CALLS.get();
    model.reset();
    postSigned(payload(phone, "wamid.during." + phone, "5511900000003", "ainda aqui"));
    assertThat(visibleBodies(tenant)).contains("ainda aqui");
    assertThat(model.called()).isFalse();
    assertThat(CALLS.get()).isEqualTo(calls);

    UUID conversationId = conversationId(tenant);
    replyAsAttendant.reply(tenant, conversationId, "Olá, sou o atendente");
    assertThat(outboundBodies(tenant)).contains("Olá, sou o atendente");

    returnConversationToBot.returnToBot(tenant, conversationId);
    assertThat(mode(tenant)).isEqualTo("bot");
    postSigned(payload(phone, "wamid.back." + phone, "5511900000003", "voltou"));
    await().atMost(Duration.ofSeconds(5)).until(model::called);
  }

  private void awaitStatus(TenantId tenantId, String status) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(statuses(tenantId)).contains(status));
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

  private void awaitEvent(String type) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(
            () ->
                assertThat(
                        jdbc.queryForObject(
                            "select count(*) from event_publication where event_type like ?",
                            Integer.class,
                            "%" + type + "%"))
                    .isGreaterThan(0));
  }

  private List<String> statuses(TenantId tenantId) {
    return inSession(
        tenantId,
        () ->
            jdbc.queryForList(
                "select delivery_status from whatsapp_message where direction = 'out'", String.class));
  }

  private List<String> visibleBodies(TenantId tenantId) {
    return inSession(tenantId, () -> jdbc.queryForList("select body from whatsapp_message", String.class));
  }

  private List<String> outboundBodies(TenantId tenantId) {
    return inSession(
        tenantId,
        () -> jdbc.queryForList("select body from whatsapp_message where direction = 'out'", String.class));
  }

  private String mode(TenantId tenantId) {
    return inSession(
        tenantId, () -> jdbc.queryForObject("select mode from whatsapp_conversation", String.class));
  }

  private UUID conversationId(TenantId tenantId) {
    return inSession(
        tenantId, () -> jdbc.queryForObject("select id from whatsapp_conversation", UUID.class));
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
