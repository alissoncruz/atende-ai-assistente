package com.atendeai.whatsapp.adapters.in.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MetaPayloadTranslatorTest {

  private final MetaPayloadTranslator translator = new MetaPayloadTranslator();

  @Test
  void translatesATextMessage() {
    byte[] body =
        """
        {"object":"whatsapp_business_account","entry":[{"changes":[{"value":{
          "metadata":{"phone_number_id":"PHONE_1"},
          "messages":[{"from":"5511999999999","id":"wamid.ABC","type":"text","text":{"body":"Oi"}}]
        }}]}]}
        """
            .getBytes(StandardCharsets.UTF_8);

    var notices = translator.translate(body);

    assertThat(notices).hasSize(1);
    assertThat(notices.getFirst().phoneNumberId()).isEqualTo("PHONE_1");
    assertThat(notices.getFirst().message().metaMessageId()).isEqualTo("wamid.ABC");
    assertThat(notices.getFirst().message().customerWaId()).isEqualTo("5511999999999");
    assertThat(notices.getFirst().message().text()).isEqualTo("Oi");
  }

  @Test
  void ignoresStatusCallbacksAndNonText() {
    byte[] body =
        """
        {"entry":[{"changes":[{"value":{
          "metadata":{"phone_number_id":"PHONE_1"},
          "statuses":[{"id":"wamid.1","status":"sent"}],
          "messages":[{"from":"5511","id":"wamid.IMG","type":"image"}]
        }}]}]}
        """
            .getBytes(StandardCharsets.UTF_8);

    assertThat(translator.translate(body)).isEmpty();
    assertThat(translator.translate("nao-json".getBytes(StandardCharsets.UTF_8))).isEmpty();
  }
}
