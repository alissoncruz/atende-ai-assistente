package com.atendeai.whatsapp.configuration;

import com.atendeai.whatsapp.adapters.in.webhook.MetaPayloadTranslator;
import com.atendeai.whatsapp.adapters.in.webhook.WhatsAppCredentials;
import com.atendeai.whatsapp.application.port.in.ReceiveWhatsAppMessage;
import com.atendeai.whatsapp.application.port.in.ReplyAsAttendant;
import com.atendeai.whatsapp.application.port.in.ReturnConversationToBot;
import com.atendeai.whatsapp.application.port.in.SendReply;
import com.atendeai.whatsapp.application.port.in.TransferToAttendant;
import com.atendeai.whatsapp.application.port.out.ChannelDirectory;
import com.atendeai.whatsapp.application.port.out.OutboundLedger;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppEvents;
import com.atendeai.whatsapp.application.port.out.WhatsAppSender;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.application.usecase.OutboundDelivery;
import com.atendeai.whatsapp.application.usecase.ReceiveWhatsAppMessageUseCase;
import com.atendeai.whatsapp.application.usecase.SendReplyUseCase;
import com.atendeai.whatsapp.application.usecase.TransferToAttendantUseCase;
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

  @Bean
  OutboundDelivery outboundDelivery(OutboundLedger ledger, WhatsAppSender sender) {
    return new OutboundDelivery(ledger, sender);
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
      OutboundDelivery delivery) {
    return new TransferToAttendantUseCase(session, channels, store, events, delivery);
  }
}
