package com.atendeai.ai.application.port.out;

public interface LanguageModel {

  ModelAnswer answer(ModelPrompt prompt);
}
