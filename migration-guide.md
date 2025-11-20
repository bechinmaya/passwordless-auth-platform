# Migration Guide

**Passwordless Authentication Module – Upgrades, Backward Compatibility & Safe Migration**
Package Root: `com.chinmaya.auth.passwordless`

This guide explains how to safely upgrade versions of the Passwordless Authentication Module, how to adopt new features, manage breaking changes, apply schema migrations, rotate token keys, and perform zero-downtime upgrades.

---

# 1. Versioning Strategy (Semantic Versioning)

The module follows **Semantic Versioning (SemVer)**:

```
MAJOR.MINOR.PATCH
```

### **MAJOR**

Breaking changes (API removal, schema redesign)

### **MINOR**

New features (new OTP provider, device flow upgrade)

### **PATCH**

Bug fixes, security patches, performance improvements

---

# 2. Compatibility Philosophy

### The module ensures:

* Non-breaking APIs within a major version
* Backward-compatible DB migrations
* Backward-compatible response formats
* Old refresh tokens remain valid after upgrades
* Auto-configurable components work seamlessly

### Breaking changes:

Only allowed in **major versions**, and always paired with:

* Migration scripts
* Compatible transitional behavior
* Deprecation warnings

---

# 3. Upgrading the Starter JAR

Add/update the version in your application:

```xml
<dependency>
  <groupId>com.chinmaya.auth.passwordless</groupId>
  <artifactId>passwordless-auth-starter</artifactId>
  <version>1.3.0</version>
</dependency>
```

### Safe Procedure

1. Run database migrations (Liquibase/Flyway)
2. Deploy module with new version
3. Allow traffic to shift gradually
4. Monitor metrics + logs
5. Rollback safely if needed (versions are forward-compatible within a major release)

---

# 4. Database Migration Strategy

Uses:

* **Liquibase** or
* **Flyway**

### Rules:

* Never rename a column without backward layer
* NEVER delete a column in the same release where code stops using it
* Always keep schema backward-compatible for at least 1 minor version
* Data migrations must be additive or reversible

---

## 4.1 Adding New Columns (Safe)

Add column → default values → update code to use → remove fallback later.

### Example:

```
ALTER TABLE v17_auth_user ADD COLUMN last_login_at TIMESTAMP NULL;
```

Backward compatible.

---

## 4.2 Removing Columns (Unsafe → Requires 2-step migration)

### Release X:

* Mark column deprecated
* Do not use it in code

### Release X+1:

* Delete column safely

---

## 4.3 Adding New Tables (Safe)

Adding tables is always safe:

* DeviceFlow tables
* WebAuthn credential table
* Audit table

---

# 5. Token Signing Key Rotation (Critical)

Token signing keys must be rotated regularly.

## 5.1 Rotation Strategy

1. Add the **new key**
2. Mark old key as **verify-only**
3. Create sessions using the new key
4. After TTL expires → remove old key

---

## 5.2 Recommended Setup

### RSA rotation config:

```yaml
passwordless:
  session:
    private-key-primary: |
      -----BEGIN PRIVATE KEY-----
      ...
    public-key-primary: |
      -----BEGIN PUBLIC KEY-----
      ...
    public-key-secondary: |
      -----BEGIN PUBLIC KEY-----
      ...
```

System verifies both keys but signs with primary.

---

# 6. Migration When Adding New Authentication Providers

## 6.1 Add WhatsApp OTP Provider

Steps:

1. Implement `SmsSender` or new provider interface
2. Register bean
3. Update YAML:

```yaml
passwordless:
  otp:
    sms:
      sender-bean: whatsAppOtpSender
```

4. No code change required
5. No DB changes required

---

## 6.2 Add New Magic Link Strategy

Example: Signed magic link instead of token hash.

Steps:

* Implement `MagicLinkGenerator`
* Override bean
* Add `redirect-domain` if needed
* No DB changes

---

## 6.3 Add New Device Login Type

If storing device metadata:

* Add new DB columns or table
* Keep backward compatibility
* Code checks for optional fields

---

# 7. Migration When Redis Is Added/Removed

### Adding Redis:

* Enable rate limiting
* Move OTP & magic-link throttle to Redis
* DB remains fallback

```
passwordless.rate-limit.enabled=true
```

### Removing Redis:

* Set `rate-limit.enabled=false`
* DB fallback is used
* No downtime

---

# 8. Backward Compatibility for API Changes

### Non-breaking API changes:

* Adding fields to response
* Adding optional request attributes
* Adding new endpoints
* Adding new authentication flows

### Breaking API changes:

* Removing a property
* Changing the shape of response
* Removing an endpoint
* Changing base path

**Must only happen in a major version**.

---

# 9. Zero-Downtime Migration Steps

### Step 1: Deploy DB migrations (safe & additive)

### Step 2: Deploy new application version with compatibility layer

### Step 3: Maintain compatibility for at least 1 minor release

### Step 4: Deprecate endpoints but do not remove

### Step 5: Remove deprecated paths in next major version

---

# 10. Blue/Green Upgrade Strategy

### Blue = old version

### Green = new version

Steps:

1. Keep both running
2. Send 5% traffic to Green
3. Monitor:

    * Login errors
    * OTP failures
    * Session refresh failures
    * Rate-limit behavior
4. Gradually increase
5. Switch fully
6. Keep Blue warm for rollback

---

# 11. Canary Release Strategy

Deploy faint traffic to new version:

```
1% → 5% → 25% → 50% → 100%
```

Rollback rules:

* Token validation errors spike
* Redis latency > 50ms
* OTP delivery errors > 2%
* DB query latency > 100ms

---

# 12. Migrating Deprecated Features

Examples:

* Old magic-link hashing algorithm
* Deprecated OTP transport
* Deprecated `session` DTO attributes

When deprecated:

* Logs emit warnings
* YAML flag available:

```yaml
passwordless.deprecation.warn=true
```

* Migration guide notes safe steps
* Removal only in next major version

---

# 13. Version Upgrade Examples

## Upgrading **1.2.x → 1.3.x**

* Minor version
* Safe
* No downtime
* Apply DB migrations
* Redeploy

## Upgrading **1.x → 2.x**

* Major version
* Read migration notes
* Must follow deprecation path
* DB cleanup expected
* Possibly new property names

---

# 14. Summary

This migration guide ensures:

* Safe upgrade paths
* Zero-downtime rollouts
* Schema changes without breaking apps
* Controlled key rotation
* Smooth provider additions
* Predictable version lifecycle

This is a complete enterprise-grade migration blueprint for long-term stability.

---
