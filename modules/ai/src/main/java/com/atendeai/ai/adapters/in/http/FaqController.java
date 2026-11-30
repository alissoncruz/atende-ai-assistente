package com.atendeai.ai.adapters.in.http;

import com.atendeai.ai.application.port.in.ManterFaq;
import com.atendeai.ai.application.port.out.FaqAdmin.FaqRecord;
import com.atendeai.shared.CurrentTenant;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestController
public class FaqController {

  public static final String FAQS = "/api/faqs";
  public static final String SETTINGS = "/api/ai-settings";

  private final CurrentTenant current;
  private final ManterFaq faq;

  public FaqController(CurrentTenant current, ManterFaq faq) {
    this.current = current;
    this.faq = faq;
  }

  @GetMapping(FAQS)
  public List<FaqRecord> list() {
    return faq.listar(current.require());
  }

  @PostMapping(FAQS)
  public ResponseEntity<IdResponse> create(@RequestBody FaqBody body) {
    UUID id = faq.criar(current.require(), body == null ? null : body.question(), body == null ? null : body.answer());
    return ResponseEntity.status(201).body(new IdResponse(id));
  }

  @PutMapping(FAQS + "/{id}")
  public void update(@PathVariable("id") UUID id, @RequestBody FaqBody body) {
    faq.atualizar(current.require(), id, body == null ? null : body.question(), body == null ? null : body.answer());
  }

  @DeleteMapping(FAQS + "/{id}")
  public void delete(@PathVariable("id") UUID id) {
    faq.apagar(current.require(), id);
  }

  @GetMapping(SETTINGS)
  public SettingsResponse readSettings() {
    return new SettingsResponse(faq.lerFallback(current.require()));
  }

  @PutMapping(SETTINGS)
  public void saveSettings(@RequestBody SettingsBody body) {
    faq.salvarFallback(current.require(), body == null ? null : body.fallbackText());
  }

  public static final class FaqBody {
    private String question;
    private String answer;

    public String question() {
      return question;
    }

    public String answer() {
      return answer;
    }

    public void setQuestion(String question) {
      this.question = question;
    }

    public void setAnswer(String answer) {
      this.answer = answer;
    }
  }

  public record IdResponse(UUID id) {}

  public record SettingsResponse(String fallbackText) {}

  public static final class SettingsBody {
    private String fallbackText;

    public String fallbackText() {
      return fallbackText;
    }

    public void setFallbackText(String fallbackText) {
      this.fallbackText = fallbackText;
    }
  }

  @RestControllerAdvice(assignableTypes = FaqController.class)
  static class Errors {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> invalid(IllegalArgumentException exception) {
      return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> missing(IllegalStateException exception) {
      return ResponseEntity.status(404).body(Map.of("error", exception.getMessage()));
    }
  }
}
