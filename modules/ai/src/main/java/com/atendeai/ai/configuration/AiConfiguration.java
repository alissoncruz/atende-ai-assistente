package com.atendeai.ai.configuration;

import com.atendeai.ai.application.port.in.AnswerMessage;
import com.atendeai.ai.application.port.in.ManterFaq;
import com.atendeai.ai.application.port.out.ChannelReplies;
import com.atendeai.ai.application.port.out.FaqAdmin;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.TenantSession;
import com.atendeai.ai.application.usecase.AnswerMessageUseCase;
import com.atendeai.ai.application.usecase.ManterFaqUseCase;
import com.atendeai.whatsapp.RecentTranscript;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AiLimits.class)
public class AiConfiguration {

  @Bean
  AnswerMessage answerMessage(
      TenantSession session,
      FaqCatalog faqs,
      LanguageModel model,
      ChannelReplies replies,
      RecentTranscript transcript,
      AiLimits limits) {
    return new AnswerMessageUseCase(
        session, faqs, model, replies, transcript, limits.getFaqMaxEntries(), limits.getFaqMaxCharacters());
  }

  @Bean
  ManterFaq manterFaq(TenantSession session, FaqAdmin admin, FaqCatalog catalog) {
    return new ManterFaqUseCase(session, admin, catalog);
  }
}
