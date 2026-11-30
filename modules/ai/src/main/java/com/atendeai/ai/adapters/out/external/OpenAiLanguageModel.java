package com.atendeai.ai.adapters.out.external;

import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.ModelAnswer;
import com.atendeai.ai.application.port.out.ModelPrompt;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "atendeai.ai.mode", havingValue = "openai", matchIfMissing = true)
public class OpenAiLanguageModel implements LanguageModel {

  private final ChatClient chatClient;

  public OpenAiLanguageModel(ChatClient.Builder chatClientBuilder) {
    this.chatClient = chatClientBuilder.build();
  }

  @Override
  public ModelAnswer answer(ModelPrompt prompt) {
    try {
      String content = chatClient.prompt().system(prompt.instructions()).user(prompt.userText()).call().content();
      if (content == null || content.isBlank() || "UNKNOWN".equalsIgnoreCase(content.trim())) {
        return ModelAnswer.unknown();
      }
      return ModelAnswer.known(content.trim());
    } catch (RuntimeException exception) {
      throw new IllegalStateException("modelo indisponivel");
    }
  }
}
