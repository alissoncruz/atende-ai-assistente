package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.ai.adapters.in.http.FaqController;
import com.atendeai.identity.adapters.in.http.AuthController;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FaqAdminTest {

  @Autowired
  private MockMvc mockMvc;

  @Test
  void faqAndSettingsStayInsideTheTenant() throws Exception {
    String emailA = "faq-" + UUID.randomUUID() + "@padaria.test";
    String emailB = "faq-" + UUID.randomUUID() + "@oficina.test";
    String tokenA = token("Padaria", emailA);
    String tokenB = token("Oficina", emailB);

    mockMvc
        .perform(
            post(FaqController.FAQS)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"  \",\"answer\":\"x\"}"))
        .andExpect(status().isBadRequest());

    MvcResult created =
        mockMvc
            .perform(
                post(FaqController.FAQS)
                    .header("Authorization", "Bearer " + tokenA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"question\":\"horario\",\"answer\":\"9-18\",\"tenant_id\":\"" + UUID.randomUUID() + "\"}"))
            .andExpect(status().isCreated())
            .andReturn();
    String id = json(created, "id");

    mockMvc
        .perform(get(FaqController.FAQS).header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("9-18"));
    mockMvc
        .perform(get(FaqController.FAQS).header("Authorization", "Bearer " + tokenB))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).doesNotContain("9-18"));

    mockMvc
        .perform(
            put(FaqController.FAQS + "/" + id)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"question\":\"horario\",\"answer\":\"10-19\"}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(
            put(FaqController.SETTINGS)
                .header("Authorization", "Bearer " + tokenA)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fallbackText\":\"volte mais tarde\"}"))
        .andExpect(status().isOk());
    mockMvc
        .perform(get(FaqController.SETTINGS).header("Authorization", "Bearer " + tokenB))
        .andExpect(status().isOk())
        .andExpect(result -> assertThat(result.getResponse().getContentAsString()).doesNotContain("volte mais tarde"));
    mockMvc
        .perform(delete(FaqController.FAQS + "/" + id).header("Authorization", "Bearer " + tokenB))
        .andExpect(status().isNotFound());
    mockMvc
        .perform(delete(FaqController.FAQS + "/" + id).header("Authorization", "Bearer " + tokenA))
        .andExpect(status().isOk());
  }

  private String token(String name, String email) throws Exception {
    mockMvc
        .perform(
            post(AuthController.SIGNUP)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"senha-forte\"}"))
        .andExpect(status().isCreated());
    MvcResult login =
        mockMvc
            .perform(
                post(AuthController.LOGIN)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"email\":\"" + email + "\",\"password\":\"senha-forte\"}"))
            .andExpect(status().isOk())
            .andReturn();
    return json(login, "accessToken");
  }

  private static String json(MvcResult result, String field) throws Exception {
    String content = result.getResponse().getContentAsString();
    String key = "\"" + field + "\":\"";
    int start = content.indexOf(key) + key.length();
    return content.substring(start, content.indexOf('"', start));
  }
}
