package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.adapters.in.http.AuthController;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.adapters.in.http.AttendantController;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppWebhookController;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.AfterAll;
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
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AttendantApiTest {

  private static final String SECRET = "test-app-secret";
  private static HttpServer server;

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private JdbcTemplate jdbc;

  @Autowired
  private PlatformTransactionManager transactions;

  @DynamicPropertySource
  static void graph(DynamicPropertyRegistry registry) throws IOException {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          exchange.getRequestBody().readAllBytes();
          byte[] body = "{\"messages\":[{\"id\":\"wamid.att\"}]}".getBytes(StandardCharsets.UTF_8);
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

  @Test
  void ownerSeesOnlyTheirConversationsAndCanHandThemBack() throws Exception {
    String emailA = "atendente-" + UUID.randomUUID() + "@padaria.test";
    String emailB = "atendente-" + UUID.randomUUID() + "@oficina.test";
    MvcResult signupB = signup("Oficina", emailB);
    String tokenA = token(signup("Padaria", emailA), emailA);
    String tokenB = token(signupB, emailB);
    String tenantB = json(signupB, "tenantId");

    String phoneA = "ATT_A_" + UUID.randomUUID();
    String phoneB = "ATT_B_" + UUID.randomUUID();
    connect(UUID.fromString(json(login(emailA), "tenantId")), phoneA);
    connect(UUID.fromString(tenantB), phoneB);
    postSigned(payload(phoneA, "wamid.a." + phoneA, "5511777000001", "oi da padaria"));
    postSigned(payload(phoneB, "wamid.b." + phoneB, "5511777000002", "oi da oficina"));

    mockMvc
        .perform(get(AttendantController.PATH).header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("5511777000001"))
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).doesNotContain("5511777000002"));
    mockMvc
        .perform(get(AttendantController.PATH).header("Authorization", "Bearer " + tokenB))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("5511777000002"))
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).doesNotContain("5511777000001"));

    UUID tenantA = UUID.fromString(json(login(emailA), "tenantId"));
    UUID conversationA = conversationId(tenantA);
    mockMvc
        .perform(
            post(AttendantController.PATH + "/" + conversationA + "/assume")
                .header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk());
    awaitText(tenantA, AttendantController.ASSUME_TEXT);

    mockMvc
        .perform(
            post(AttendantController.PATH + "/" + conversationA + "/reply")
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"estou aqui\",\"tenant_id\":\"" + tenantB + "\"}"))
        .andExpect(status().isOk());
    awaitText(tenantA, "estou aqui");
    assertThat(bodies(UUID.fromString(tenantB))).doesNotContain("estou aqui");

    mockMvc
        .perform(
            get(AttendantController.PATH + "/" + conversationA + "/messages")
                .header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("oi da padaria"));

    mockMvc
        .perform(
            post(AttendantController.PATH + "/" + conversationA + "/return")
                .header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk());
    assertThat(mode(tenantA)).isEqualTo("bot");
    mockMvc.perform(get(AttendantController.PATH)).andExpect(status().isUnauthorized());
  }

  private MvcResult signup(String name, String email) throws Exception {
    return mockMvc
        .perform(
            post(AuthController.SIGNUP)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"senha-forte\"}"))
        .andExpect(status().isCreated())
        .andReturn();
  }

  private String token(MvcResult signup, String email) throws Exception {
    return json(login(email), "accessToken");
  }

  private MvcResult login(String email) throws Exception {
    return mockMvc
        .perform(
            post(AuthController.LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"senha-forte\"}"))
        .andExpect(status().isOk())
        .andReturn();
  }

  private void connect(UUID tenantId, String phoneNumberId) {
    inSession(
        TenantId.of(tenantId),
        () ->
            jdbc.update(
                "insert into whatsapp_channel (id, tenant_id, phone_number_id) values (?, ?, ?)",
                UUID.randomUUID(),
                tenantId,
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

  private void awaitText(UUID tenantId, String text) {
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(bodies(tenantId)).contains(text));
  }

  private java.util.List<String> bodies(UUID tenantId) {
    return inSession(TenantId.of(tenantId), () -> jdbc.queryForList("select body from whatsapp_message", String.class));
  }

  private UUID conversationId(UUID tenantId) {
    return inSession(
        TenantId.of(tenantId), () -> jdbc.queryForObject("select id from whatsapp_conversation", UUID.class));
  }

  private String mode(UUID tenantId) {
    return inSession(
        TenantId.of(tenantId), () -> jdbc.queryForObject("select mode from whatsapp_conversation", String.class));
  }

  private <T> T inSession(TenantId tenantId, java.util.function.Supplier<T> work) {
    return new TransactionTemplate(transactions)
        .execute(
            status -> {
              jdbc.execute("SET LOCAL ROLE atendeai_app");
              jdbc.queryForObject(
                  "select set_config('app.tenant_id', ?, true)", String.class, tenantId.value().toString());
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

  private static String json(MvcResult result, String field) throws Exception {
    String content = result.getResponse().getContentAsString();
    String key = "\"" + field + "\":\"";
    int start = content.indexOf(key) + key.length();
    return content.substring(start, content.indexOf('"', start));
  }
}
