package com.atendeai.ai.adapters.out.persistence;

import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.ai.domain.model.ReplyDecision;
import com.atendeai.shared.TenantId;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcFaqCatalog implements FaqCatalog {

  private final JdbcTemplate jdbc;

  public JdbcFaqCatalog(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<FaqEntry> list(TenantId tenantId) {
    return jdbc.query(
        "select question, answer from ai_faq where tenant_id = ? order by question",
        (rs, row) -> new FaqEntry(rs.getString("question"), rs.getString("answer")),
        tenantId.value());
  }

  @Override
  public String fallbackText(TenantId tenantId) {
    List<String> texts =
        jdbc.query(
            "select fallback_text from ai_settings where tenant_id = ?",
            (rs, row) -> rs.getString("fallback_text"),
            tenantId.value());
    return texts.isEmpty() ? ReplyDecision.DEFAULT_FALLBACK : texts.getFirst();
  }
}
