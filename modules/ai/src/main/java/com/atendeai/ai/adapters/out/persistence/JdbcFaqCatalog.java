package com.atendeai.ai.adapters.out.persistence;

import com.atendeai.ai.application.port.out.FaqAdmin;
import com.atendeai.ai.application.port.out.FaqCatalog;
import com.atendeai.ai.domain.model.FaqEntry;
import com.atendeai.ai.domain.model.ReplyDecision;
import com.atendeai.shared.TenantId;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcFaqCatalog implements FaqCatalog, FaqAdmin {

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

  @Override
  public UUID insert(TenantId tenantId, FaqEntry entry) {
    UUID id = UUID.randomUUID();
    jdbc.update(
        "insert into ai_faq (id, tenant_id, question, answer) values (?, ?, ?, ?)",
        id,
        tenantId.value(),
        entry.question(),
        entry.answer());
    return id;
  }

  @Override
  public List<FaqRecord> listAll(TenantId tenantId) {
    return jdbc.query(
        "select id, question, answer from ai_faq where tenant_id = ? order by question",
        (rs, row) -> new FaqRecord(rs.getObject("id", UUID.class), rs.getString("question"), rs.getString("answer")),
        tenantId.value());
  }

  @Override
  public boolean update(TenantId tenantId, UUID id, FaqEntry entry) {
    return jdbc.update(
            "update ai_faq set question = ?, answer = ? where tenant_id = ? and id = ?",
            entry.question(),
            entry.answer(),
            tenantId.value(),
            id)
        == 1;
  }

  @Override
  public boolean delete(TenantId tenantId, UUID id) {
    return jdbc.update("delete from ai_faq where tenant_id = ? and id = ?", tenantId.value(), id) == 1;
  }

  @Override
  public void saveFallback(TenantId tenantId, String text) {
    jdbc.update(
        """
        insert into ai_settings (tenant_id, fallback_text) values (?, ?)
        on conflict (tenant_id) do update set fallback_text = excluded.fallback_text
        """,
        tenantId.value(),
        text);
  }
}
