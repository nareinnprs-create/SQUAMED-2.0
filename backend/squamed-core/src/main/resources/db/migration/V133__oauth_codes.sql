-- 08.01: authorization_code. A human approves a client in the portal; the code that comes back is
-- single-use, short-lived and bound to the client, the redirect URI and the approved scopes.
CREATE TABLE IF NOT EXISTS ecosystem.oauth_code (
  id UUID PRIMARY KEY,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  created_by UUID,
  updated_by UUID,
  version BIGINT NOT NULL DEFAULT 0,
  client_id UUID NOT NULL,
  app_id UUID NOT NULL,
  user_id UUID NOT NULL,
  code_hash VARCHAR(64) NOT NULL,
  redirect_uri TEXT NOT NULL,
  scopes TEXT NOT NULL,
  expires_at TIMESTAMPTZ NOT NULL,
  used_at TIMESTAMPTZ,
  CONSTRAINT uq_oauth_code_hash UNIQUE (code_hash)
);
