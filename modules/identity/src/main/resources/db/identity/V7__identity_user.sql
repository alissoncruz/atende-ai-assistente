CREATE TABLE identity_user (
  id uuid PRIMARY KEY,
  tenant_id uuid NOT NULL,
  email text NOT NULL,
  password_hash text NOT NULL,
  role text NOT NULL,
  CONSTRAINT identity_user_email_unique UNIQUE (email),
  CONSTRAINT identity_user_role CHECK (role = 'owner'),
  CONSTRAINT identity_user_email_present CHECK (length(btrim(email)) > 0),
  CONSTRAINT identity_user_hash_present CHECK (length(password_hash) > 0),
  CONSTRAINT identity_user_tenant FOREIGN KEY (tenant_id) REFERENCES identity_tenant (id)
);

ALTER TABLE identity_user ENABLE ROW LEVEL SECURITY;
ALTER TABLE identity_user FORCE ROW LEVEL SECURITY;

CREATE POLICY identity_user_isolation ON identity_user
  USING (
    tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
    OR current_setting('app.identity_login', true) = '1'
  )
  WITH CHECK (
    tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid
  );

CREATE OR REPLACE FUNCTION identity_user_by_email(p_email text)
RETURNS TABLE (id uuid, tenant_id uuid, password_hash text, role text)
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  PERFORM set_config('app.identity_login', '1', true);
  RETURN QUERY
    SELECT u.id, u.tenant_id, u.password_hash, u.role
      FROM identity_user u
     WHERE u.email = lower(btrim(p_email))
     LIMIT 1;
  PERFORM set_config('app.identity_login', '', true);
EXCEPTION
  WHEN OTHERS THEN
    PERFORM set_config('app.identity_login', '', true);
    RAISE;
END;
$$;

REVOKE ALL ON FUNCTION identity_user_by_email(text) FROM PUBLIC;
REVOKE ALL ON identity_user FROM PUBLIC;
GRANT SELECT, INSERT, UPDATE, DELETE ON identity_user TO atendeai_app;
GRANT EXECUTE ON FUNCTION identity_user_by_email(text) TO atendeai_app;
