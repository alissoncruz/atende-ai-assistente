package com.atendeai.whatsapp.adapters.in.webhook;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "whatsapp")
public class WhatsAppCredentials {

  private String appSecret = "";

  private String verifyToken = "";

  public String appSecret() {
    return appSecret;
  }

  public void setAppSecret(String appSecret) {
    this.appSecret = appSecret == null ? "" : appSecret;
  }

  public void setVerifyToken(String verifyToken) {
    this.verifyToken = verifyToken == null ? "" : verifyToken;
  }

  public boolean matchesVerifyToken(String presented) {
    return WhatsAppWebhookController.sameSecret(verifyToken, presented);
  }
}
