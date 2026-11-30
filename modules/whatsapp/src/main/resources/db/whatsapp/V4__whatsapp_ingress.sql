CREATE TABLE whatsapp_channel (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  phone_number_id text NOT NULL,
  CONSTRAINT whatsapp_channel_phone_unique UNIQUE (phone_number_id)
);

CREATE TABLE whatsapp_conversation (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  customer_wa_id text NOT NULL,
  mode text NOT NULL,
  CONSTRAINT whatsapp_conversation_mode CHECK (mode IN ('bot', 'human')),
  CONSTRAINT whatsapp_conversation_customer UNIQUE (tenant_id, customer_wa_id)
);

CREATE TABLE whatsapp_message (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  conversation_id uuid NOT NULL,
  meta_message_id text NOT NULL,
  body text NOT NULL,
  CONSTRAINT whatsapp_message_meta_unique UNIQUE (tenant_id, meta_message_id),
  CONSTRAINT whatsapp_message_conversation FOREIGN KEY (conversation_id) REFERENCES whatsapp_conversation (id)
);

ALTER TABLE whatsapp_channel ENABLE ROW LEVEL SECURITY;
ALTER TABLE whatsapp_channel FORCE ROW LEVEL SECURITY;
ALTER TABLE whatsapp_conversation ENABLE ROW LEVEL SECURITY;
ALTER TABLE whatsapp_conversation FORCE ROW LEVEL SECURITY;
ALTER TABLE whatsapp_message ENABLE ROW LEVEL SECURITY;
ALTER TABLE whatsapp_message FORCE ROW LEVEL SECURITY;

CREATE POLICY whatsapp_channel_isolation ON whatsapp_channel
  USING (
    tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
    OR current_setting('app.channel_lookup', true) = '1'
  )
  WITH CHECK (
    tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
  );

CREATE POLICY whatsapp_conversation_isolation ON whatsapp_conversation
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY whatsapp_message_isolation ON whatsapp_message
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE OR REPLACE FUNCTION whatsapp_resolve_tenant(p_phone_number_id text)
RETURNS uuid
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  found uuid;
BEGIN
  PERFORM set_config('app.channel_lookup', '1', true);
  SELECT tenant_id INTO found
    FROM whatsapp_channel
   WHERE phone_number_id = p_phone_number_id;
  PERFORM set_config('app.channel_lookup', '', true);
  RETURN found;
END;
$$;

REVOKE ALL ON FUNCTION whatsapp_resolve_tenant(text) FROM PUBLIC;
REVOKE ALL ON whatsapp_channel, whatsapp_conversation, whatsapp_message FROM PUBLIC;
GRANT SELECT, INSERT, UPDATE, DELETE ON whatsapp_channel, whatsapp_conversation, whatsapp_message TO atendeai_app;
GRANT EXECUTE ON FUNCTION whatsapp_resolve_tenant(text) TO atendeai_app;
