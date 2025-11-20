# Database Schema

**PostgreSQL • auth_ prefix • scalable • partition-ready**

This document defines the **complete PostgreSQL schema** for the Passwordless Authentication Module.
All table names follow the **`auth_`** prefix convention for clarity and modularity.

---

# 1. Design Goals

### ✔ Scalable

Handle millions of authentication events/day.

### ✔ Secure

Never store tokens or OTPs in plain text.

### ✔ Auditable

Every login attempt must be traceable.

### ✔ Clean Architecture Compliant

Entities belong to persistence layer; core is database-agnostic.

### ✔ Partition-Friendly

High-volume tables can be partitioned easily.

---

# 2. Entity Relationship Diagram (ERD)

```mermaid
erDiagram
    auth_user ||--o{ auth_session : has
    auth_user ||--o{ auth_magic_link : requests
    auth_user ||--o{ auth_email_otp : requests
    auth_user ||--o{ auth_sms_otp : requests
    auth_user ||--o{ auth_webauthn_credential : owns
    auth_user ||--o{ auth_device : uses

    auth_user {
        UUID id PK
        text email
        text phone
        timestamptz created_at
        timestamptz updated_at
    }

    auth_session {
        UUID id PK
        UUID user_id FK
        text device_info
        timestamptz expires_at
        boolean active
    }
```

---

# 3. Table Definitions (DDL)

## 3.1 `auth_user`

Stores basic user identity information.

```sql
CREATE TABLE auth_user (
    id              UUID PRIMARY KEY,
    email           TEXT UNIQUE,
    phone           TEXT UNIQUE,
    display_name    TEXT,
    is_active       BOOLEAN DEFAULT TRUE,
    created_at      TIMESTAMPTZ DEFAULT NOW(),
    updated_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_auth_user_email ON auth_user(email);
CREATE INDEX idx_auth_user_phone ON auth_user(phone);
```

---

## 3.2 `auth_magic_link`

Stores magic link tokens (hashed).

```sql
CREATE TABLE auth_magic_link (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    token_hash      TEXT NOT NULL,
    expires_at      TIMESTAMPTZ NOT NULL,
    used_at         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_auth_magic_link_user ON auth_magic_link(user_id);
CREATE INDEX idx_auth_magic_link_expires ON auth_magic_link(expires_at);
```

---

## 3.3 `auth_email_otp`

Stores OTPs for email login.

```sql
CREATE TABLE auth_email_otp (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    otp_hash        TEXT NOT NULL,
    attempts        INT DEFAULT 0,
    max_attempts    INT DEFAULT 5,
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_email_otp_user ON auth_email_otp(user_id);
CREATE INDEX idx_email_otp_expires ON auth_email_otp(expires_at);
```

---

## 3.4 `auth_sms_otp`

Similar to email OTP but for phone-based login.

```sql
CREATE TABLE auth_sms_otp (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    otp_hash        TEXT NOT NULL,
    attempts        INT DEFAULT 0,
    max_attempts    INT DEFAULT 5,
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_sms_otp_user ON auth_sms_otp(user_id);
CREATE INDEX idx_sms_otp_expires ON auth_sms_otp(expires_at);
```

---

## 3.5 `auth_webauthn_credential`

Stores WebAuthn public key credentials.

```sql
CREATE TABLE auth_webauthn_credential (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    credential_id   BYTEA UNIQUE NOT NULL,
    public_key      BYTEA NOT NULL,
    sign_count      BIGINT,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_webauthn_user ON auth_webauthn_credential(user_id);
```

---

## 3.6 `auth_session`

Stores session metadata.

```sql
CREATE TABLE auth_session (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    refresh_token_hash TEXT NOT NULL,
    device_info     TEXT,
    ip_address      TEXT,
    user_agent      TEXT,
    created_at      TIMESTAMPTZ DEFAULT NOW(),
    expires_at      TIMESTAMPTZ NOT NULL,
    active          BOOLEAN DEFAULT TRUE
);
```

Indexes:

```sql
CREATE INDEX idx_auth_session_user ON auth_session(user_id);
CREATE INDEX idx_auth_session_expires ON auth_session(expires_at);
```

---

## 3.7 `auth_device`

Tracks devices (optional for security scoring).

```sql
CREATE TABLE auth_device (
    id              UUID PRIMARY KEY,
    user_id         UUID REFERENCES auth_user(id),
    device_fingerprint TEXT,
    os              TEXT,
    browser         TEXT,
    last_seen       TIMESTAMPTZ DEFAULT NOW(),
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_auth_device_user ON auth_device(user_id);
```

---

## 3.8 `auth_audit_log`

Stores detailed audit events.

```sql
CREATE TABLE auth_audit_log (
    id              BIGSERIAL PRIMARY KEY,
    user_id         UUID,
    event_type      TEXT NOT NULL,
    event_data      JSONB,
    ip_address      TEXT,
    user_agent      TEXT,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Indexes:

```sql
CREATE INDEX idx_auth_audit_user ON auth_audit_log(user_id);
CREATE INDEX idx_auth_audit_event ON auth_audit_log(event_type);
CREATE INDEX idx_auth_audit_created ON auth_audit_log(created_at);
```

---

## 3.9 `auth_rate_limit`

Tracks rate limits for OTP attempts, magic links, and login attempts.

```sql
CREATE TABLE auth_rate_limit (
    id              BIGSERIAL PRIMARY KEY,
    key             TEXT NOT NULL,
    count           INT DEFAULT 0,
    expires_at      TIMESTAMPTZ NOT NULL,
    created_at      TIMESTAMPTZ DEFAULT NOW()
);
```

Index:

```sql
CREATE UNIQUE INDEX idx_rate_limit_key ON auth_rate_limit(key);
```

---

# 4. Partitioning Strategy

The following tables are high-volume and should use **monthly or weekly partitioning**:

| Table                             | Rationale                 |
| --------------------------------- | ------------------------- |
| `auth_audit_log`                  | Millions of events        |
| `auth_session`                    | Many sessions per user    |
| `auth_magic_link`                 | Frequent magic link usage |
| `auth_email_otp` / `auth_sms_otp` | Extremely frequent        |

Example partition:

```sql
CREATE TABLE auth_audit_log_2025_11 PARTITION OF auth_audit_log
FOR VALUES FROM ('2025-11-01') TO ('2025-12-01');
```

Partition automatically by month via cron or Flyway.

---

# 5. Token Hashing Strategy

Tokens/OTPs must **never** be stored in plain form.

Recommended:

```
token_hash = base64( SHA256(token + user-specific-salt) )
```

or Argon2id for enhanced security.

---

# 6. Cascading & Cleanup

Use scheduled job to:

* Delete expired OTPs
* Delete consumed magic links
* Deactivate stale sessions
* Purge old rate limit entries

Example:

```sql
DELETE FROM auth_email_otp WHERE expires_at < NOW();
```

---

# 7. Summary

The schema is:

* Scalable
* Secure
* Extensible
* Clean Architecture compliant
* Optimized for PostgreSQL

This DDL forms the foundation for all authentication flows.

---
