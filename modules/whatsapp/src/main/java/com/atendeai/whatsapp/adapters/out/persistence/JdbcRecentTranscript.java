package com.atendeai.whatsapp.adapters.out.persistence;

import com.atendeai.shared.TenantId;
import com.atendeai.whatsapp.RecentTranscript;
import com.atendeai.whatsapp.application.port.out.TenantSession;
import com.atendeai.whatsapp.domain.model.TranscriptWindow;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class JdbcRecentTranscript implements RecentTranscript {

  static final int FETCH_LIMIT = 10;

  private final JdbcTemplate jdbc;
  private final TenantSession session;

  public JdbcRecentTranscript(JdbcTemplate jdbc, TenantSession session) {
    this.jdbc = jdbc;
    this.session = session;
  }

  @Override
  public List<String> latest(UUID tenantId, UUID conversationId, int maxMessages, int maxCharacters) {
    List<String> lines = new ArrayList<>();
    session.open(
        TenantId.of(tenantId),
        () ->
            lines.addAll(
                jdbc.query(
                    """
                    select direction, body
                      from whatsapp_message
                     where tenant_id = ? and conversation_id = ?
                     order by created_at desc, id desc
                     limit ?
                    """,
                    (rs, row) -> line(rs.getString("direction"), rs.getString("body")),
                    tenantId,
                    conversationId,
                    FETCH_LIMIT)));
    Collections.reverse(lines);
    return TranscriptWindow.clip(lines, maxMessages, maxCharacters);
  }

  private static String line(String direction, String body) {
    String speaker = "out".equals(direction) ? "loja" : "cliente";
    return speaker + ": " + (body == null ? "" : body);
  }
}
