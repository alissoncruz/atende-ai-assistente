package com.atendeai.whatsapp.adapters.in.webhook;

import com.atendeai.whatsapp.application.port.in.ReceiveWhatsAppMessage;
import com.atendeai.whatsapp.domain.model.InboundNotice;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WhatsAppWebhookController {

  public static final String PATH = "/webhooks/whatsapp";

  private final WhatsAppCredentials credentials;
  private final MetaPayloadTranslator translator;
  private final ReceiveWhatsAppMessage receive;

  public WhatsAppWebhookController(
      WhatsAppCredentials credentials, MetaPayloadTranslator translator, ReceiveWhatsAppMessage receive) {
    this.credentials = credentials;
    this.translator = translator;
    this.receive = receive;
  }

  @GetMapping(PATH)
  public ResponseEntity<String> verify(
      @RequestParam(name = "hub.mode", required = false) String mode,
      @RequestParam(name = "hub.verify_token", required = false) String token,
      @RequestParam(name = "hub.challenge", required = false) String challenge) {
    if (!"subscribe".equals(mode) || challenge == null || !credentials.matchesVerifyToken(token)) {
      return ResponseEntity.status(403).build();
    }
    return ResponseEntity.ok().contentType(new MediaType("text", "plain", StandardCharsets.UTF_8)).body(challenge);
  }

  @PostMapping(PATH)
  public ResponseEntity<Void> receive(HttpServletRequest request) throws IOException {
    byte[] body = request.getInputStream().readAllBytes();
    if (!MetaSignature.matches(body, request.getHeader("X-Hub-Signature-256"), credentials.appSecret())) {
      return ResponseEntity.status(403).build();
    }
    for (InboundNotice notice : translator.translate(body)) {
      receive.receive(notice);
    }
    return ResponseEntity.ok().build();
  }

  static boolean sameSecret(String expected, String presented) {
    if (expected == null || expected.isBlank() || presented == null) {
      return false;
    }
    return MessageDigest.isEqual(
        expected.getBytes(StandardCharsets.UTF_8), presented.getBytes(StandardCharsets.UTF_8));
  }
}
