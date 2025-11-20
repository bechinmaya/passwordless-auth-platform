# Configuration Guide

**Passwordless Authentication Module – Spring Boot Starter Properties**
Package Root: `com.chinmaya.auth.passwordless`
Base Path: `/auth/v1`

This document lists all configuration properties exposed by the starter, default values, how to override providers, and real-world YAML examples.

---

# 1. Overview

The passwordless authentication module is fully configurable through:

* `application.yml` / `application.properties`
* Environment variables
* Custom provider beans
* Conditional enabling/disabling of features

All properties live under:

```
passwordless.*
```

---

# 2. MASTER CONFIGURATION TREE (Overview)

```yaml
passwordless:
  enabled: true

  magic-link:
    enabled: true
    expiry-minutes: 10
    redirect-domain-whitelist: []
    sender-bean: defaultMagicLinkGenerator

  otp:
    email:
      enabled: true
      expiry-seconds: 180
      max-attempts: 5
      sender-bean: defaultEmailSender
    sms:
      enabled: true
      expiry-seconds: 180
      max-attempts: 5
      sender-bean: defaultSmsSender

  session:
    access-token-expiry: 3600
    refresh-token-expiry-days: 30
    issuer: passwordless-auth
    private-key: ""
    public-key: ""
    hmac-secret: ""

  rate-limit:
    enabled: true
    otp-per-minute: 5
    magic-link-per-minute: 3
    ip-based: true

  webauthn:
    enabled: true
    rp-id: example.com
    rp-name: Passwordless Auth
    origins: []
    attestation: none

  device-flow:
    enabled: true
    expiry-minutes: 10

  logging:
    audit-enabled: true
```

---

# 3. Base Module Configuration

### **Enable/Disable Entire Module**

```yaml
passwordless:
  enabled: true
```

Useful for testing, or disabling module in certain profiles.

---

# 4. Magic Link Configuration

```yaml
passwordless:
  magic-link:
    enabled: true
    expiry-minutes: 10
    redirect-domain-whitelist:
      - "example.com"
      - "myapp.io"
    sender-bean: defaultMagicLinkGenerator
```

### Properties

| Property                               | Description                                    | Default |
| -------------------------------------- | ---------------------------------------------- | ------- |
| `magic-link.enabled`                   | Enable/disable magic link flow                 | true    |
| `magic-link.expiry-minutes`            | Token expiry                                   | 10      |
| `magic-link.redirect-domain-whitelist` | Allowed redirect domains for security          | empty   |
| `magic-link.sender-bean`               | Name of bean implementing `MagicLinkGenerator` | default |

### Override Example

```java
@Bean("customMagicLinkGenerator")
public MagicLinkGenerator generator() { ... }
```

YAML:

```yaml
passwordless:
 magic-link:
   sender-bean: customMagicLinkGenerator
```

---

# 5. OTP CONFIGURATION

```yaml
passwordless:
  otp:
    email:
      enabled: true
      expiry-seconds: 180
      max-attempts: 5
      sender-bean: defaultEmailSender
    sms:
      enabled: true
      expiry-seconds: 180
      max-attempts: 5
      sender-bean: defaultSmsSender
```

### Override Example

```java
@Bean("awsSesEmailSender")
public EmailSender sender() { ... }
```

```yaml
passwordless:
  otp:
    email:
      sender-bean: awsSesEmailSender
```

---

# 6. SESSION CONFIGURATION (Token Model)

Hybrid Model:

* **JWT access token**
* **Opaque refresh token**

```yaml
passwordless:
  session:
    access-token-expiry: 3600     # in seconds
    refresh-token-expiry-days: 30
    issuer: "passwordless-auth"
    private-key: ""               # RSA private key (PEM)
    public-key: ""                # RSA public key (PEM)
    hmac-secret: ""               # alternative for HMAC tokens
```

### Option A – RSA Signed Tokens

```yaml
passwordless:
  session:
    private-key: |
      -----BEGIN PRIVATE KEY-----
      ...
    public-key: |
      -----BEGIN PUBLIC KEY-----
      ...
```

### Option B – HMAC Signed Tokens

```yaml
passwordless:
  session:
    hmac-secret: "very-long-secret-value"
```

---

# 7. RATE LIMITING CONFIGURATION

```yaml
passwordless:
  rate-limit:
    enabled: true
    otp-per-minute: 5
    magic-link-per-minute: 3
    ip-based: true
```

### How Used

* OTP requests limited to `otp-per-minute` per email/phone
* Magic links limited to `magic-link-per-minute` per email
* Optional IP-based throttling

---

# 8. WEBAUTHN CONFIGURATION

```yaml
passwordless:
  webauthn:
    enabled: true
    rp-id: example.com
    rp-name: "Passwordless Auth"
    origins:
      - "https://example.com"
      - "https://app.example.com"
    attestation: none
```

### Notes:

* `rp-id` MUST match domain
* origins must include UI origins
* attestation usually `"none"` for privacy

---

# 9. DEVICE FLOW CONFIGURATION

```yaml
passwordless:
  device-flow:
    enabled: true
    expiry-minutes: 10
```

Used in QR-code login, TV login, IoT authentication.

---

# 10. LOGGING CONFIGURATION

```yaml
passwordless:
  logging:
    audit-enabled: true
```

Audit events stored in:

* `auth_audit_log`

---

# 11. OVERRIDING PROVIDERS (Beans)

## 11.1 Override Email Provider

```java
@Bean("customEmailSender")
public EmailSender emailSender() {
    return new MyEmailSender();
}
```

```yaml
passwordless:
  otp:
    email:
      sender-bean: customEmailSender
```

---

## 11.2 Override SMS Provider

```yaml
passwordless:
  otp:
    sms:
      sender-bean: twilioSmsSender
```

---

## 11.3 Override Magic Link Generator

```yaml
passwordless:
  magic-link:
    sender-bean: magicLinkAwsSes
```

---

## 11.4 Override Token Signer

```java
@Bean("customTokenSigner")
public TokenSigner signer() { ... }
```

```yaml
passwordless:
  session:
    signer-bean: customTokenSigner
```

---

## 11.5 Override Rate Limiter

```java
@Bean("redisRateLimiter")
public RateLimiter rateLimiter() { ... }
```

```yaml
passwordless:
  rate-limit:
    provider-bean: redisRateLimiter
```

---

# 12. ENVIRONMENT VARIABLE SUPPORT

Equivalent env variables:

```
PASSWORDLESS_MAGIC_LINK_ENABLED=true
PASSWORDLESS_OTP_EMAIL_EXPIRY_SECONDS=300
PASSWORDLESS_SESSION_ACCESS_TOKEN_EXPIRY=7200
PASSWORDLESS_WEBAUTHN_RP_ID=mydomain.com
```

---

# 13. REAL-WORLD EXAMPLES

## Example: Production Setup

```yaml
passwordless:
  enabled: true

  magic-link:
    expiry-minutes: 20
    redirect-domain-whitelist:
      - "myapp.com"
      - "client.myapp.com"

  otp:
    email:
      sender-bean: awsSesEmailSender
    sms:
      sender-bean: twilioSmsSender

  session:
    access-token-expiry: 3600
    refresh-token-expiry-days: 45
    issuer: "auth.mycompany.com"
    private-key: ${JWT_PRIVATE_KEY}
    public-key: ${JWT_PUBLIC_KEY}

  rate-limit:
    otp-per-minute: 3
    magic-link-per-minute: 2

  webauthn:
    rp-id: myapp.com
    origins:
      - "https://myapp.com"
      - "https://app.myapp.com"

  logging:
    audit-enabled: true
```

---

# 14. SUMMARY

This configuration system allows:

* Full customization
* Secure provider swapping
* Production-ready token setup
* Feature toggling
* Integration flexibility

Every piece of the passwordless module can be tuned or overridden from the host application.

---
