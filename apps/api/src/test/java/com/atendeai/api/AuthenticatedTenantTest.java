package com.atendeai.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.identity.adapters.in.http.AuthController;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppWebhookController;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TenantProbeController.class)
class AuthenticatedTenantTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void tokenTenantOpensTheSessionAndTheBodyIsIgnored() throws Exception {
    String emailA = "dona-" + UUID.randomUUID() + "@padaria.test";
    String emailB = "dono-" + UUID.randomUUID() + "@oficina.test";
    String password = "senha-forte";
    signup("Padaria A", emailA, password);
    MvcResult createdB = signup("Oficina B", emailB, password);
    String tenantB = json(createdB, "tenantId");
    String token = json(login(emailA, password), "accessToken");

    mockMvc
        .perform(
            post("/api/probe")
                .header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tenant_id\":\"" + tenantB + "\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.users").value(1))
        .andExpect(jsonPath("$.ignoredBodyTenant").value(tenantB))
        .andExpect(jsonPath("$.setting").value(json(login(emailA, password), "tenantId")));

    mockMvc.perform(post("/api/probe")).andExpect(status().isUnauthorized());
    mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    mockMvc
        .perform(
            get(WhatsAppWebhookController.PATH)
                .param("hub.mode", "subscribe")
                .param("hub.verify_token", "test-verify-token")
                .param("hub.challenge", "12345"))
        .andExpect(status().isOk());
  }

  private MvcResult signup(String name, String email, String password) throws Exception {
    return mockMvc
        .perform(
            post(AuthController.SIGNUP)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
        .andExpect(status().isCreated())
        .andReturn();
  }

  private MvcResult login(String email, String password) throws Exception {
    return mockMvc
        .perform(
            post(AuthController.LOGIN)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
        .andExpect(status().isOk())
        .andReturn();
  }

  private static String json(MvcResult result, String field) throws Exception {
    String content = result.getResponse().getContentAsString();
    String key = "\"" + field + "\":\"";
    int start = content.indexOf(key) + key.length();
    return content.substring(start, content.indexOf('"', start));
  }
}
