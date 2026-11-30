ALTER TABLE whatsapp_message
  ADD COLUMN created_at timestamptz NOT NULL DEFAULT clock_timestamp();
