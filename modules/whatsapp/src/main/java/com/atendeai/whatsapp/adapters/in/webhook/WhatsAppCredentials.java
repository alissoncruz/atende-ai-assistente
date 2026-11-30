package com.atendeai.whatsapp.adapters.in.webhook;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "whatsapp")
public class WhatsAppCredentials {

  private String appSecret = "";

  private String verifyToken = "";

  private String accessToken = "";

  private String graphBaseUrl = "https://graph.facebook.com/v21.0";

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

  public String accessToken() {
    return accessToken;
  }

  public void setAccessToken(String accessToken) {
    this.accessToken = accessToken == null ? "" : accessToken;
  }

  public String graphBaseUrl() {
    return graphBaseUrl;
  }

  public void setGraphBaseUrl(String graphBaseUrl) {
    if (graphBaseUrl != null && !graphBaseUrl.isBlank()) {
      this.graphBaseUrl = graphBaseUrl.endsWith("/") ? graphBaseUrl.substring(0, graphBaseUrl.length() - 1) : graphBaseUrl;
    }
  }
}
