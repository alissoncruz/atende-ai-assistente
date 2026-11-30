DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'atendeai_app') THEN
    CREATE ROLE atendeai_app NOLOGIN NOSUPERUSER NOBYPASSRLS NOINHERIT;
  END IF;
END $$;

GRANT atendeai_app TO CURRENT_USER;

CREATE TABLE identity_tenant (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  name text NOT NULL,
  CONSTRAINT identity_tenant_id_matches_tenant CHECK (id = tenant_id),
  CONSTRAINT identity_tenant_name_present CHECK (length(btrim(name)) > 0)
);

ALTER TABLE identity_tenant ENABLE ROW LEVEL SECURITY;
ALTER TABLE identity_tenant FORCE ROW LEVEL SECURITY;

CREATE POLICY identity_tenant_isolation ON identity_tenant
  USING (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
  WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

REVOKE ALL ON identity_tenant FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO atendeai_app;
GRANT SELECT, INSERT, UPDATE, DELETE ON identity_tenant TO atendeai_app;
