package com.atendeai.whatsapp.adapters.in.http;

import com.atendeai.shared.CurrentTenant;
import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.HandoffRequested;
import com.atendeai.whatsapp.application.port.in.ReplyAsAttendant;
import com.atendeai.whatsapp.application.port.in.ReturnConversationToBot;
import com.atendeai.whatsapp.application.port.in.TransferToAttendant;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.application.port.out.WhatsAppStore;
import com.atendeai.whatsapp.domain.model.Conversation;
import com.atendeai.whatsapp.domain.model.StoredLine;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestController
public class AttendantController {

  public static final String PATH = "/api/conversations";
  public static final String ASSUME_TEXT = "Vou chamar um atendente.";

  private final CurrentTenant current;
  private final TenantSession session;
  private final WhatsAppStore store;
  private final TransferToAttendant transfer;
  private final ReplyAsAttendant reply;
  private final ReturnConversationToBot returnToBot;

  public AttendantController(
      CurrentTenant current,
      TenantSession session,
      WhatsAppStore store,
      TransferToAttendant transfer,
      ReplyAsAttendant reply,
      ReturnConversationToBot returnToBot) {
    this.current = current;
    this.session = session;
    this.store = store;
    this.transfer = transfer;
    this.reply = reply;
    this.returnToBot = returnToBot;
  }

  @GetMapping(PATH)
  public List<ConversationView> list() {
    TenantId tenantId = current.require();
    List<Conversation> found = new ArrayList<>();
    session.open(tenantId, () -> found.addAll(store.list(tenantId)));
    return found.stream().map(ConversationView::of).toList();
  }

  @GetMapping(PATH + "/{id}/messages")
  public List<MessageView> history(@PathVariable("id") UUID id) {
    TenantId tenantId = current.require();
    List<StoredLine> lines = new ArrayList<>();
    session.open(tenantId, () -> lines.addAll(store.history(tenantId, id)));
    return lines.stream().map(line -> new MessageView(line.direction(), line.body())).toList();
  }

  @PostMapping(PATH + "/{id}/assume")
  public void assume(@PathVariable("id") UUID id) {
    TenantId tenantId = current.require();
    transfer.transfer(new HandoffRequested(tenantId.value(), id, ASSUME_TEXT));
  }

  @PostMapping(PATH + "/{id}/reply")
  public void reply(@PathVariable("id") UUID id, @RequestBody ReplyBody body) {
    reply.reply(current.require(), id, body == null ? null : body.text());
  }

  @PostMapping(PATH + "/{id}/return")
  public void returnToBot(@PathVariable("id") UUID id) {
    returnToBot.returnToBot(current.require(), id);
  }

  public record ConversationView(UUID id, String customerWaId, String mode) {
    static ConversationView of(Conversation conversation) {
      return new ConversationView(conversation.id(), conversation.customerWaId(), conversation.mode().stored());
    }
  }

  public record MessageView(String direction, String body) {}

  public static final class ReplyBody {
    private String text;

    public String text() {
      return text;
    }

    public void setText(String text) {
      this.text = text;
    }

    @Override
    public String toString() {
      return "ReplyBody";
    }
  }

  @RestControllerAdvice(assignableTypes = AttendantController.class)
  static class Errors {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException exception) {
      return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> missing(IllegalStateException exception) {
      if ("conversa ausente".equals(exception.getMessage())) {
        return ResponseEntity.status(404).body(Map.of("error", exception.getMessage()));
      }
      return ResponseEntity.status(409).body(Map.of("error", exception.getMessage()));
    }
  }
}
