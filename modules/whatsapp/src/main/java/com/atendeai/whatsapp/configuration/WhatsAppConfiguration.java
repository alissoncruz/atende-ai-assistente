package com.atendeai.whatsapp.configuration;

import com.atendeai.whatsapp.adapters.in.webhook.MetaPayloadTranslator;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppCredentials;
import com.atendeai.whatsapp.application.port.in.ReceiveWhatsAppMessage;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.application.usecase.ReceiveWhatsAppMessageUseCase;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(WhatsAppCredentials.class)
public class WhatsAppConfiguration {

  @Bean
  MetaPayloadTranslator metaPayloadTranslator() {
    return new MetaPayloadTranslator();
  }

  @Bean
  ReceiveWhatsAppMessage receiveWhatsAppMessage(
      ChannelDirectory channels, TenantSession session, WhatsAppStore store, WhatsAppEvents events) {
    return new ReceiveWhatsAppMessageUseCase(channels, session, store, events);
  }
}
