package com.atendeai.ai.configuration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "atendeai.ai")
public class AiLimits {

  private int faqMaxEntries = 20;

  private int faqMaxCharacters = 4000;

  public int getFaqMaxEntries() {
    return faqMaxEntries;
  }

  public void setFaqMaxEntries(int faqMaxEntries) {
    this.faqMaxEntries = faqMaxEntries;
  }

  public int getFaqMaxCharacters() {
    return faqMaxCharacters;
  }

  public void setFaqMaxCharacters(int faqMaxCharacters) {
    this.faqMaxCharacters = faqMaxCharacters;
  }
}
