ALTER TABLE whatsapp_message
  ADD COLUMN direction text NOT NULL DEFAULT 'in',
  ADD COLUMN delivery_status text NOT NULL DEFAULT 'stored',
  ADD COLUMN outbound_key text,
  ADD COLUMN provider_message_id text;

ALTER TABLE whatsapp_message
  ADD CONSTRAINT whatsapp_message_direction CHECK (direction IN ('in', 'out')),
  ADD CONSTRAINT whatsapp_message_delivery CHECK (delivery_status IN ('stored', 'pending', 'sent', 'failed'));

CREATE UNIQUE INDEX whatsapp_message_outbound_key
  ON whatsapp_message (tenant_id, outbound_key)
  WHERE outbound_key IS NOT NULL;
