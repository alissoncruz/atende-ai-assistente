package com.atendeai.whatsapp.configuration;

import com.atendeai.whatsapp.adapters.in.webhook.MetaPayloadTranslator;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppCredentials;
import com.atendeai.whatsapp.application.port.in.ReceiveWhatsAppMessage;
import com.atendeai.whatsapp.application.port.in.ReplyAsAttendant;
import com.atendeai.whatsapp.application.port.in.ReturnConversationToBot;
import com.atendeai.whatsapp.application.port.in.SendReply;
import com.atendeai.whatsapp.application.port.in.TransferToAttendant;
import com.atendeai.whatsapp.DeliveryMetrics;
import com.atendeai.whatsapp.application.Pause;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.CustomerCareWindow;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.application.usecase.OutboundDelivery;
import com.atendeai.whatsapp.application.usecase.ReceiveWhatsAppMessageUseCase;
import com.atendeai.whatsapp.application.usecase.SendReplyUseCase;
import com.atendeai.whatsapp.application.usecase.TransferToAttendantUseCase;
import java.time.Duration;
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
      ChannelDirectory channels,
      TenantSession session,
      WhatsAppStore store,
      WhatsAppEvents events,
      DeliveryMetrics metrics) {
    return new ReceiveWhatsAppMessageUseCase(channels, session, store, events, metrics);
  }

  @Bean
  Pause pause() {
    return (Duration duration) -> {
      try {
        Thread.sleep(duration.toMillis());
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        throw new IllegalStateException("espera interrompida");
      }
    };
  }

  @Bean
  OutboundDelivery outboundDelivery(
      OutboundLedger ledger,
      WhatsAppSender sender,
      CustomerCareWindow window,
      Pause pause,
      DeliveryMetrics metrics) {
    return new OutboundDelivery(ledger, sender, window, pause, metrics);
  }

  @Bean
  SendReply sendReply(
      TenantSession session, ChannelDirectory channels, WhatsAppStore store, OutboundDelivery delivery) {
    return new SendReplyUseCase(session, channels, store, delivery);
  }

  @Bean
  TransferToAttendantUseCase transferToAttendant(
      TenantSession session,
      ChannelDirectory channels,
      WhatsAppStore store,
      WhatsAppEvents events,
      OutboundDelivery delivery,
      DeliveryMetrics metrics) {
    return new TransferToAttendantUseCase(session, channels, store, events, delivery, metrics);
  }
}
