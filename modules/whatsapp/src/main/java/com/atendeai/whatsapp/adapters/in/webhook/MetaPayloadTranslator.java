package com.atendeai.whatsapp.adapters.in.webhook;

import com.atendeai.whatsapp.domain.model.InboundNotice;
import com.atendeai.whatsapp.domain.model.InboundText;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

public final class MetaPayloadTranslator {

  private final ObjectMapper mapper = new ObjectMapper();

  public List<InboundNotice> translate(byte[] body) {
    try {
      JsonNode root = mapper.readTree(body);
      List<InboundNotice> notices = new ArrayList<>();
      for (JsonNode entry : root.path("entry")) {
        for (JsonNode change : entry.path("changes")) {
          readValue(change.path("value"), notices);
        }
      }
      return List.copyOf(notices);
    } catch (Exception exception) {
      return List.of();
    }
  }

  private static void readValue(JsonNode value, List<InboundNotice> notices) {
    String phoneNumberId = value.path("metadata").path("phone_number_id").asText("");
    for (JsonNode message : value.path("messages")) {
      if (!"text".equals(message.path("type").asText())) {
        continue;
      }
      String metaMessageId = message.path("id").asText("");
      String customerWaId = message.path("from").asText("");
      String text = message.path("text").path("body").asText("");
      if (phoneNumberId.isBlank() || metaMessageId.isBlank() || customerWaId.isBlank() || text.isBlank()) {
        continue;
      }
      notices.add(new InboundNotice(phoneNumberId, new InboundText(metaMessageId, customerWaId, text)));
    }
  }
}
