package com.atendeai.whatsapp.adapters.out.external;

import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppCredentials;
import com.atendeai.whatsapp.application.SendRejected;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GraphWhatsAppSender implements WhatsAppSender {

  private final WhatsAppCredentials credentials;
  private final RestClient restClient;
  private final ObjectMapper mapper = new ObjectMapper();

  public GraphWhatsAppSender(WhatsAppCredentials credentials) {
    this.credentials = credentials;
    this.restClient = RestClient.builder().baseUrl(credentials.graphBaseUrl()).build();
  }

  @Override
  public String send(String phoneNumberId, String customerWaId, String text) {
    String token = credentials.accessToken();
    if (token == null || token.isBlank()) {
      throw new IllegalStateException("token de acesso ausente");
    }
    ObjectNode body = mapper.createObjectNode();
    body.put("messaging_product", "whatsapp");
    body.put("to", customerWaId);
    body.put("type", "text");
    body.putObject("text").put("body", text);
    JsonNode response =
        restClient
            .post()
            .uri("/{phoneNumberId}/messages", phoneNumberId)
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .body(body)
            .retrieve()
            .onStatus(
                status -> status.isError(),
                (request, httpResponse) -> {
                  int code = httpResponse.getStatusCode().value();
                  throw new SendRejected(code == 429 || code >= 500);
                })
            .body(JsonNode.class);
    if (response == null) {
      return "";
    }
    return response.path("messages").path(0).path("id").asText("");
  }
}
