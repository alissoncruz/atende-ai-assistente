package com.atendeai.api;

import com.atendeai.ai.application.port.out.LanguageModel;
import com.atendeai.ai.application.port.out.ModelAnswer;
import com.atendeai.ai.application.port.out.ModelPrompt;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "atendeai.ai.mode", havingValue = "fake")
public class FakeLanguageModel implements LanguageModel {

  private final AtomicBoolean called = new AtomicBoolean();
  private final AtomicReference<String> lastInstructions = new AtomicReference<>();
  private final AtomicReference<String> lastUserText = new AtomicReference<>();

  @Override
  public ModelAnswer answer(ModelPrompt prompt) {
    called.set(true);
    lastInstructions.set(prompt.instructions());
    lastUserText.set(prompt.userText());
    if (prompt.userText().contains("FALHA")) {
      throw new IllegalStateException("modelo indisponivel");
    }
    if (prompt.userText().contains("NAO_SEI")) {
      return ModelAnswer.unknown();
    }
    return ModelAnswer.known("resposta-fake");
  }

  public boolean called() {
    return called.get();
  }

  public String lastInstructions() {
    return lastInstructions.get();
  }

  public String lastUserText() {
    return lastUserText.get();
  }

  public void reset() {
    called.set(false);
    lastInstructions.set(null);
    lastUserText.set(null);
  }
}
