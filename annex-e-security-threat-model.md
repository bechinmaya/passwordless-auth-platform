# Annex E — Security Threat Model

**STRIDE + MITRE ATT&CK + Abuse Cases + Countermeasures**
**Full Enterprise-Grade Security Threat Model (Anchor-Navigable)**

---

# Table of Contents

* [1. Overview](#1-overview)
* [2. Methodologies Used](#2-methodologies-used)
* [3. System Components in Scope](#3-system-components-in-scope)
* [4. Data Flow Diagram (DFD)](#4-data-flow-diagram-dfd)
* [5. STRIDE Threat Model](#5-stride-threat-model)

    * [5.1 Spoofing](#51-spoofing)
    * [5.2 Tampering](#52-tampering)
    * [5.3 Repudiation](#53-repudiation)
    * [5.4 Information Disclosure](#54-information-disclosure)
    * [5.5 Denial of Service](#55-denial-of-service)
    * [5.6 Elevation of Privilege](#56-elevation-of-privilege)
* [6. MITRE ATT&CK Mapping](#6-mitre-attck-mapping)
* [7. Abuse & Misuse Case Library](#7-abuse--misuse-case-library)
* [8. Threat Actors](#8-threat-actors)
* [9. Security Controls & Mitigations](#9-security-controls--mitigations)
* [10. Cryptographic Controls](#10-cryptographic-controls)
* [11. Secrets Management Strategy](#11-secrets-management-strategy)
* [12. Secure SDLC & CI/CD Controls](#12-secure-sdlc--cicd-controls)
* [13. Logging, Auditing & Forensics](#13-logging-auditing--forensics)
* [14. Incident Response Plan](#14-incident-response-plan)
* [15. Compliance Mapping](#15-compliance-mapping)
* [16. Appendix](#16-appendix)

---

# 1. Overview

This annex provides a full security threat model for the **Passwordless + Identity + Federation + Token Gateway + RBAC** authentication platform.

It includes:

* STRIDE classification
* MITRE ATT&CK mapping
* Abuse scenarios
* Cryptographic controls
* Secure SDLC requirements
* Forensic readiness & incident detection

---

# 2. Methodologies Used

### ✔ STRIDE (Microsoft Model)

Spoofing, Tampering, Repudiation, Information Disclosure, DoS, Elevation of Privilege.

### ✔ MITRE ATT&CK

Real-world adversarial tactics & techniques.

### ✔ DFD-Based Threat Enumeration

Flows for:

* Passwordless login
* WebAuthn
* OIDC/SAML federation
* Session refresh
* Token issuance

### ✔ Abuse Case Analysis

Threats from malicious users, botnets, compromised devices.

---

# 3. System Components in Scope

| Component           | Description                            |
| ------------------- | -------------------------------------- |
| Passwordless Module | OTP, Magic Link, WebAuthn, Device Flow |
| Identity Core       | User profiles, linking, attributes     |
| Token Gateway       | JWT minting/verification               |
| Federation          | OIDC/SAML integrations                 |
| RBAC                | Roles, permissions, policy engine      |
| API Gateway         | Hardening, rate limits                 |
| Redis               | Rate limit & temporary data            |
| PostgreSQL          | Persistent identity & session storage  |

---

# 4. Data Flow Diagram (DFD)

```mermaid
flowchart LR
    U[User] -->|OTP/Magic Link/WebAuthn| A[Auth API]
    A -->|Verify Tokens| TG[Token Gateway]
    A -->|Read/Write| DB[(PostgreSQL)]
    A -->|Throttle/Rate Limit| R[(Redis)]
    A -->|Federation Redirect/Callback| IDP[OIDC/SAML IdP]
    TG -->|JWKs| G[API Gateway]
    G --> A
```

---

# 5. STRIDE Threat Model

## 5.1 Spoofing

| Threat             | Description                     | Mitigation                            |
| ------------------ | ------------------------------- | ------------------------------------- |
| Credential theft   | Stolen OTP, magic link, cookies | Hash OTP, short TTL, domain whitelist |
| Token forgery      | Attacker signs fake JWT         | RSA/ECDSA signatures, JWK rotation    |
| Fake IdP responses | Forged SAML/OIDC tokens         | Signature validation, issuer pinning  |
| Session fixation   | Reusing session identifiers     | Regenerate tokens on login            |

---

## 5.2 Tampering

| Threat            | Description                 | Mitigation                            |
| ----------------- | --------------------------- | ------------------------------------- |
| DB data tampering | Altering user/session data  | RBAC for DB access, row-level hashing |
| OTP manipulation  | Altering OTP in transit     | TLS 1.3 everywhere                    |
| Token tampering   | JWT header/payload mutation | Verify signature, reject “alg:none”   |
| Log tampering     | Remove evidence             | Centralized logs (immutable), Loki    |

---

## 5.3 Repudiation

| Threat               | Description                 | Mitigation                       |
| -------------------- | --------------------------- | -------------------------------- |
| User denies login    | No trace linking user → IdP | Signed audit logs with trace IDs |
| Admin denies changes | No audit trail              | Role-based audit records         |

---

## 5.4 Information Disclosure

| Threat                  | Description              | Mitigation                    |
| ----------------------- | ------------------------ | ----------------------------- |
| OTP leakage             | Email/SMS interception   | No plain OTP logs, hashing    |
| Magic link interception | Open redirects           | Redirect whitelist, short TTL |
| Token exposure          | Logged JWTs              | Log token hashes only         |
| User data leakage       | Over-broad API responses | Response filtering, ABAC      |

---

## 5.5 Denial of Service

| Threat                  | Description                  | Mitigation                                |
| ----------------------- | ---------------------------- | ----------------------------------------- |
| OTP brute force         | Automated OTP spam           | Rate limits, cooldown, device fingerprint |
| Magic link request spam | Email flooding               | Abuse detection, IP throttling            |
| DB exhaustion           | Overloading session creation | PgBouncer, caching, circuit breaker       |
| Redis exhaustion        | Rate limit flood             | Cluster mode, eviction policy             |

---

## 5.6 Elevation of Privilege

| Threat                  | Description             | Mitigation                         |
| ----------------------- | ----------------------- | ---------------------------------- |
| Privilege escalation    | Attacker modifies roles | Only Admin API modifies RBAC       |
| Stolen refresh token    | Privilege access        | Token hashing, IP-binding optional |
| Malicious IdP tampering | Claim manipulation      | Hard claim validation rules        |

---

# 6. MITRE ATT&CK Mapping

| MITRE Technique | Threat              | Mitigation                  |
| --------------- | ------------------- | --------------------------- |
| **T1078**       | Valid account abuse | WebAuthn, risk scoring      |
| **T1556.004**   | Federation misuse   | Strong OIDC/SAML validation |
| **T1110**       | Brute force         | Rate limits + cooldown      |
| **T1550.002**   | Token replay        | jti + replay cache          |
| **T1027**       | Obfuscated payloads | WAF + body limits           |
| **T1190**       | API exploitation    | Gateway hardening           |

---

# 7. Abuse & Misuse Case Library

### Abuse Case 1: OTP Brute Force

Attacker repeatedly tries OTP combinations.

**Mitigation:** IP-rate limit, device fingerprint, lockout.

### Abuse Case 2: Magic Link Cycling

Attacker spams request magic links to a victim.

**Mitigation:** per-identity throttle, CAPTCHA (optional).

### Abuse Case 3: IdP Injection

Malicious IdP impersonates a real one.

**Mitigation:** Pin issuer + metadata.

### Abuse Case 4: Refresh Token Theft

Attacker gets refresh token & refreshes session.

**Mitigation:** hash refresh tokens + jti expiry.

---

# 8. Threat Actors

| Actor         | Capability  | Intent                          |
| ------------- | ----------- | ------------------------------- |
| Script Kiddie | Low         | Spam OTP                        |
| Competitor    | Medium      | Abuse magic links               |
| Insider       | Medium/High | PII extraction                  |
| Nation-State  | High        | Break crypto, intercept traffic |
| Botnet        | Medium      | DoS attacks                     |

---

# 9. Security Controls & Mitigations

### Controls include:

* JWT validation at gateway
* Strong MFA (WebAuthn)
* Rate limiting on OTP
* DDoS SaaS integration
* HSTS + TLS 1.3
* Regular key rotation
* Redis replication & failover
* One-way hashing of tokens
* Enforced redirect whitelists

---

# 10. Cryptographic Controls

| Component                     | Algorithm                 | Notes                   |
| ----------------------------- | ------------------------- | ----------------------- |
| Access Token                  | RS256 or ES256            | Short TTL (≤1h)         |
| Refresh Token Hash            | SHA-256 + pepper          | Stored hashed           |
| OTP Hash                      | Argon2id                  | Salted                  |
| Federation Token Verification | JWK (OIDC) / X.509 (SAML) | Strict signature checks |

### TLS

* TLS 1.3 preferred
* Disable weak ciphers
* Enable OCSP stapling

---

# 11. Secrets Management Strategy

### Use:

* Vault
* AWS Secrets Manager
* GCP Secret Manager

### Secrets:

* OTP pepper
* JWT signing keys
* OAuth client secrets
* SAML certificates

Rotation every **90–180 days**.

---

# 12. Secure SDLC & CI/CD Controls

### Automation

* SAST: SonarQube/SonarCloud
* DAST: OWASP ZAP
* Dependency scanning: Snyk

### Pipeline Requirements

* No secrets in build logs
* Mandatory unit + integration tests
* Container scanning (Trivy)
* Signed container images

---

# 13. Logging, Auditing & Forensics

### Mandatory Logs

* LoginSuccessEvent
* LoginFailureEvent
* OtpRequestedEvent
* IdP callback validation
* All session activities

### Forensic Readiness

Logs must be:

* Immutable
* Timestamped
* With `traceId` correlation

---

# 14. Incident Response Plan

### IR Workflow

1. Detect abnormal authentication activity
2. Trigger automated alert
3. Block affected tokens
4. Invalidate sessions (logout-all)
5. Rotate keys (if needed)
6. Forensic log retrieval
7. Report metrics

### Severity Levels

* Sev0: Key compromise
* Sev1: Federation vulnerability
* Sev2: OTP abuse surge

---

# 15. Compliance Mapping

| Framework            | Coverage                          |
| -------------------- | --------------------------------- |
| **OWASP ASVS L2/L3** | Fully aligned                     |
| **NIST 800-63A/B**   | AAL2 compliant with WebAuthn      |
| **GDPR**             | Pseudonymized session identifiers |
| **ISO 27001**        | Secrets, crypto, logs             |

---

# 16. Appendix

### Reference Standards

* FIDO2 WebAuthn
* OIDC Core
* SAML 2.0
* TLS 1.3 RFC8446
* NIST 800-63

### Recommended Tools

* Trivy, Snyk
* Hashicorp Vault
* OpenTelemetry
* Loki + Promtail

---
