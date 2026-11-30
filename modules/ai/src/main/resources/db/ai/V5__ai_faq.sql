CREATE TABLE ai_faq (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  question text NOT NULL,
  answer text NOT NULL,
  CONSTRAINT ai_faq_text_present CHECK (length(btrim(question)) > 0 AND length(btrim(answer)) > 0)
);

CREATE TABLE ai_settings (
  tenant_id uuid PRIMARY KEY,
  fallback_text text NOT NULL,
  CONSTRAINT ai_settings_fallback_present CHECK (length(btrim(fallback_text)) > 0)
);

ALTER TABLE ai_faq ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_faq FORCE ROW LEVEL SECURITY;
ALTER TABLE ai_settings ENABLE ROW LEVEL SECURITY;
ALTER TABLE ai_settings FORCE ROW LEVEL SECURITY;

CREATE POLICY ai_faq_isolation ON ai_faq
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY ai_settings_isolation ON ai_settings
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

REVOKE ALL ON ai_faq, ai_settings FROM PUBLIC;
GRANT SELECT, INSERT, UPDATE, DELETE ON ai_faq, ai_settings TO atendeai_app;
