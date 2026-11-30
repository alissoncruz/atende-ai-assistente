package com.atendeai.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.atendeai.api.web.CorrelationIdFilter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiFoundationTest {

  @Autowired
  private DataSource dataSource;

  @Autowired
  private MockMvc mockMvc;

  @Test
  void flywayKeepsBaselineAndKnownTables() throws Exception {
    try (Connection connection = dataSource.getConnection()) {
      List<String> versions = new ArrayList<>();
      try (var statement =
              connection.prepareStatement(
                  "select version from flyway_schema_history where success = true order by installed_rank");
          ResultSet result = statement.executeQuery()) {
        while (result.next()) {
          versions.add(result.getString(1));
        }
      }
      assertThat(versions).containsExactly("1", "2", "3", "4", "5", "6", "7", "8", "9");
      List<String> tables = new ArrayList<>();
      try (ResultSet result =
          connection.getMetaData().getTables(null, "public", "%", new String[] {"TABLE"})) {
        while (result.next()) {
          tables.add(result.getString("TABLE_NAME"));
        }
      }
      assertThat(tables)
          .containsExactlyInAnyOrder(
              "flyway_schema_history",
              "identity_tenant",
              "identity_user",
              "event_publication",
              "whatsapp_channel",
              "whatsapp_conversation",
              "whatsapp_message",
              "ai_faq",
              "ai_settings");
    }
  }

  @Test
  void healthKeepsCorrelationId() throws Exception {
    mockMvc
        .perform(get("/actuator/health").header(CorrelationIdFilter.HEADER, "req-1"))
        .andExpect(status().isOk())
        .andExpect(header().string(CorrelationIdFilter.HEADER, "req-1"));
  }

  @Test
  void healthGeneratesCorrelationId() throws Exception {
    mockMvc
        .perform(get("/actuator/health"))
        .andExpect(status().isOk())
        .andExpect(header().exists(CorrelationIdFilter.HEADER));
  }

  @Test
  void metricsStayOffThePublicActuator() throws Exception {
    mockMvc.perform(get("/actuator/metrics")).andExpect(status().isNotFound());
  }
}
