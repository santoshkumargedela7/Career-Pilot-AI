CREATE TABLE IF NOT EXISTS careerpilot_accounts (
 id bigserial PRIMARY KEY, username varchar(50) NOT NULL, email varchar(254) UNIQUE,
 password_hash varchar(255) NOT NULL, enabled boolean NOT NULL, created_at timestamptz NOT NULL
);
ALTER TABLE careerpilot_accounts ALTER COLUMN email DROP NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS cp_username ON careerpilot_accounts(lower(username));
CREATE TABLE IF NOT EXISTS interview_history (
 id bigserial PRIMARY KEY, topic varchar(255) NOT NULL, experience double precision NOT NULL,
 difficulty varchar(255) NOT NULL, question_count integer NOT NULL, ai_response jsonb NOT NULL,
 created_at timestamptz NOT NULL, account_id bigint NOT NULL REFERENCES careerpilot_accounts(id)
);
CREATE TABLE IF NOT EXISTS document_embeddings (
 id bigserial PRIMARY KEY, document_id uuid, file_name varchar(255), file_type varchar(20),
 chunk_index integer, start_word integer, end_word integer, word_count integer, content text NOT NULL,
 embedding real[] NOT NULL, source varchar(255), category varchar(100), created_at timestamptz,
 account_id bigint NOT NULL REFERENCES careerpilot_accounts(id)
);
-- Leave legacy records unassigned until ownership is verified.
ALTER TABLE interview_history ADD COLUMN IF NOT EXISTS account_id bigint REFERENCES careerpilot_accounts(id);
ALTER TABLE document_embeddings ADD COLUMN IF NOT EXISTS account_id bigint REFERENCES careerpilot_accounts(id);
CREATE INDEX IF NOT EXISTS cp_history ON interview_history(account_id,created_at DESC,id DESC);
CREATE INDEX IF NOT EXISTS cp_documents ON document_embeddings(account_id,document_id,chunk_index);
CREATE INDEX IF NOT EXISTS cp_candidates ON document_embeddings(account_id,id DESC);
CREATE TABLE IF NOT EXISTS study_state (
 account_id bigint PRIMARY KEY REFERENCES careerpilot_accounts(id) ON DELETE CASCADE,
 revision bigint NOT NULL DEFAULT 0, payload jsonb NOT NULL DEFAULT '{"saved":{},"done":{},"goal":5}'
);
ALTER TABLE interview_history ADD COLUMN IF NOT EXISTS request_id uuid;
CREATE UNIQUE INDEX IF NOT EXISTS cp_request ON interview_history(account_id,request_id);

CREATE TABLE IF NOT EXISTS login_otp (
 account_id bigint PRIMARY KEY REFERENCES careerpilot_accounts(id) ON DELETE CASCADE,
 challenge uuid UNIQUE NOT NULL, digest text NOT NULL, email varchar(254) NOT NULL,
 sent_at timestamptz NOT NULL, attempts integer NOT NULL DEFAULT 0,
 window_start timestamptz NOT NULL, sends integer NOT NULL
);

CREATE TABLE IF NOT EXISTS mock_interviews (
 id uuid PRIMARY KEY, account_id bigint NOT NULL REFERENCES careerpilot_accounts(id) ON DELETE CASCADE,
 updated_at timestamptz NOT NULL DEFAULT now(), revision int NOT NULL DEFAULT 0, payload jsonb NOT NULL
);
CREATE INDEX IF NOT EXISTS mock_owner ON mock_interviews(account_id,updated_at DESC);

CREATE TABLE IF NOT EXISTS job_applications (
 id uuid PRIMARY KEY, account_id bigint NOT NULL REFERENCES careerpilot_accounts(id) ON DELETE CASCADE,
 revision int NOT NULL DEFAULT 0, details jsonb NOT NULL, updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS job_applications_owner ON job_applications(account_id, updated_at DESC);

ALTER TABLE careerpilot_accounts ADD COLUMN IF NOT EXISTS full_name varchar(100);
CREATE TABLE IF NOT EXISTS email_challenges (
 purpose varchar(12) NOT NULL, email varchar(254) NOT NULL, challenge uuid UNIQUE NOT NULL,
 digest text NOT NULL, attempts integer NOT NULL DEFAULT 0, sent_at timestamptz NOT NULL,
 window_start timestamptz NOT NULL, sends integer NOT NULL, PRIMARY KEY(purpose,email)
);
