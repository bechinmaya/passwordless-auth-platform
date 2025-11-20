# Annex C — Federation Integration Playbook

**OIDC + SAML + Enterprise IdP Playbook**
**Google-Style Engineering Document (Fully Linked / Anchor-Navigable)**

---

# Table of Contents

* [1. Overview](#1-overview)
* [2. Goals & Non-Goals](#2-goals--non-goals)
* [3. Supported Federation Protocols](#3-supported-federation-protocols)
* [4. High-Level Architecture](#4-high-level-architecture)
* [5. Federation Flow Diagrams](#5-federation-flow-diagrams)
* [6. Identity Linking Model](#6-identity-linking-model)
* [7. Attribute Mapping Guide](#7-attribute-mapping-guide)
* [8. OIDC Integration Playbook](#8-oidc-integration-playbook)
* [9. SAML Integration Playbook](#9-saml-integration-playbook)
* [10. Multi-Tenant Federation Rules](#10-multi-tenant-federation-rules)
* [11. Provisioning & Deprovisioning (JIT + SCIM)](#11-provisioning--deprovisioning-jit--scim)
* [12. Security Model & Validation Rules](#12-security-model--validation-rules)
* [13. Error Handling & Recovery](#13-error-handling--recovery)
* [14. Deployment & Config Examples](#14-deployment--config-examples)
* [15. Testing Strategy](#15-testing-strategy)
* [16. Rollout Strategy](#16-rollout-strategy)
* [17. Troubleshooting Guide](#17-troubleshooting-guide)
* [18. Appendix](#18-appendix)

---

# 1. Overview

Federation allows external Identity Providers (IdPs) such as **Azure AD**, **Google Workspace**, **Okta**, and **generic OIDC/SAML providers** to authenticate users into the platform.

This playbook defines:

* Architecture
* Mapping strategies
* Validation rules
* Security flows
* Production-grade configurations
* Error handling
* Multi-tenant patterns

---

# 2. Goals & Non-Goals

## Goals

* Provide a unified framework for OIDC + SAML federation
* Ensure secure, standards-compliant validation
* Support enterprise IdPs with flexible mapping rules
* Allow Just-in-Time provisioning
* Allow linking multiple external identities to one user
* Support multiple tenants with isolated IdP configs

## Non-Goals

* Full IGA governance (covered in future roadmap)
* Workforce directory sync (beyond SCIM basics)
* Legacy proprietary IdPs (custom integration possible)

---

# 3. Supported Federation Protocols

| Protocol                         | Supported | Notes                           |
| -------------------------------- | --------- | ------------------------------- |
| **OIDC Authorization Code Flow** | ✔         | Default + recommended           |
| **OIDC Hybrid Flow**             | ✔         | For advanced IdPs               |
| **SAML 2.0**                     | ✔         | Traditional enterprise IdPs     |
| **SCIM 2.0**                     | ✔         | For provisioning/deprovisioning |

---

# 4. High-Level Architecture

```
                        +----------------------+
                        | External IdP (OIDC)  |
                        | or SAML Provider     |
                        +----------+-----------+
                                   |
                                   | Redirect / Assertion
                                   |
        +----------+     +---------v----------+
        | Browser  | --> | Federation Module  |
        +----------+     | (Callback Handler) |
                         +---------+----------+
                                   |
                                   | Maps IdP identity
                                   v
                      +---------------------------+
                      | Identity Linking Service  |
                      +-------------+-------------+
                                    |
                                    v
                            +-------------+
                            |   Session   |
                            +-------------+
```

---

# 5. Federation Flow Diagrams

## 5.1 OIDC Flow (Authorization Code)

```mermaid
sequenceDiagram
    participant U as User
    participant B as Browser
    participant A as Auth Platform
    participant I as IdP (OIDC)

    U->>B: Go to /auth/federation/{provider}/login
    B->>A: GET /login
    A->>I: Redirect with state + nonce
    I->>U: Authenticate
    I->>A: Redirect with authorization code
    A->>I: Token exchange (code -> id_token + access_token)
    A->>A: Validate signature, nonce, claims
    A->>A: Identity linking
    A->>U: Create session → return JWT
```

## 5.2 SAML Flow (SP-Initiated)

```mermaid
sequenceDiagram
    participant U as User
    participant A as Auth Platform (SP)
    participant IDP as SAML Provider

    U->>A: GET /saml/login
    A->>IDP: Redirect (AuthnRequest)
    IDP->>U: Authentication
    IDP->>A: POST SAMLResponse
    A->>A: Validate signature + audience + conditions
    A->>A: Identity linking
    A->>U: Create session
```

---

# 6. Identity Linking Model

A user may authenticate via multiple sources:

```
User
 ├── EmailPassword (optional future)
 ├── WebAuthn
 ├── OTP
 ├── OIDCProvider[google]
 ├── OIDCProvider[azure]
 └── SAMLProvider[okta]
```

### Linking Rules

Order of precedence:

1. **Email Match (verified email)**
2. **IdP-specific immutable claim**
3. **Manual admin linking**

---

# 7. Attribute Mapping Guide

Mapping occurs from **IdP Claims → Internal Identity Model**.

| Internal Field | OIDC Claim                         | SAML Attribute         |
| -------------- | ---------------------------------- | ---------------------- |
| email          | `email`, `preferred_username`      | `mail`, `emailAddress` |
| name           | `name`, `given_name + family_name` | `displayName`          |
| externalId     | `sub`                              | `NameID`               |
| tenantId       | custom claim                       | custom attribute       |

### Mapping Configuration Example

```yaml
federation:
  providers:
    google:
      type: oidc
      attribute-maps:
        email: "email"
        name: "name"
        external-id: "sub"
```

---

# 8. OIDC Integration Playbook

## 8.1 Required Endpoints

* `.well-known/openid-configuration`
* `/authorize`
* `/token`
* `/userinfo`
* `jwks_uri`

## 8.2 Validation Steps

* Validate HTTPS
* Validate issuer matches config
* Validate client_id
* Validate nonce
* Validate audience
* Validate JWK signature
* Validate exp, iat, auth_time

## 8.3 Supported Flows

* Authorization Code (Recommended)
* PKCE Required

## 8.4 Example Config

```yaml
federation:
  providers:
    google:
      type: oidc
      client-id: xxx
      client-secret: yyy
      scopes: ["openid", "email", "profile"]
      redirect-uri: https://app.com/auth/callback/google
```

---

# 9. SAML Integration Playbook

## 9.1 Required Inputs

* IdP Metadata URL
* X.509 Signing certificate
* Entity ID
* ACS URL (Assertion Consumer Service)

## 9.2 Validation Steps

* Signature verification
* Timestamp checks
* Audience restriction validation
* Replay detection
* NameID format validation

## 9.3 Configuration Example

```yaml
federation:
  providers:
    okta:
      type: saml
      metadata-url: https://okta.com/.../metadata
      entity-id: "passwordless-auth"
      attribute-maps:
        email: "Email"
        external-id: "UserID"
```

---

# 10. Multi-Tenant Federation Rules

Each **tenant** may define multiple providers:

```
tenantA → google-workspace
tenantB → azure-ad + okta
tenantC → custom-oidc
```

Rules:

* IdP configs are scoped to tenant
* Identity linking checks tenant boundaries
* Tokens include tenantId claim

---

# 11. Provisioning & Deprovisioning (JIT + SCIM)

## 11.1 JIT Provisioning Flow

If a user does not exist:

1. Create user
2. Link identity
3. Mark as Active
4. Trigger post-provision event

## 11.2 SCIM Support

Optional SCIM endpoints:

* `/scim/v2/Users`
* `/scim/v2/Groups`

Supported operations:

* Create
* Patch
* Deactivate

---

# 12. Security Model & Validation Rules

### Must Validate

* Audience
* Issuer
* Nonce (OIDC)
* InResponseTo (SAML)
* Signature
* Timestamps
* Replay

### Recommended Hardening

* Force PKCE
* Enforce HTTPS-only
* Auto-rotate keys
* Detect anomalous IdP responses

---

# 13. Error Handling & Recovery

| Error             | Recommended Handling    |
| ----------------- | ----------------------- |
| invalid_nonce     | Restart login           |
| expired_code      | Restart login           |
| bad_signature     | Block + alert           |
| attribute_missing | Fail gracefully         |
| IdP_down          | Circuit breaker + retry |

---

# 14. Deployment & Config Examples

## 14.1 Spring Boot YML Structure

```yaml
federation:
  enabled: true
  providers:
    google:
      type: oidc
      client-id: abc
      client-secret: xyz
    azure:
      type: oidc
      tenant-id: 12345
    okta:
      type: saml
      metadata-url: https://...
```

---

# 15. Testing Strategy

## 15.1 Unit Tests

* Claim mapping
* Nonce validation
* Signature verification

## 15.2 Integration Tests

* Testcontainers + WireMock for IdPs
* SAML metadata parsing
* JWT verification

## 15.3 End-to-End

* Full redirect flow
* Token exchange
* Identity link creation

---

# 16. Rollout Strategy

## Step-by-Step

1. Enable provider in staging
2. Validate redirect
3. Validate callback
4. Enable for internal users
5. Monitor error rates
6. Roll out tenant by tenant
7. Enable globally

---

# 17. Troubleshooting Guide

### Common Issues

* **Invalid audience** → Check client ID
* **Bad signature** → Check JWK URL
* **Clock skew** → Allow ±2 min drift
* **403 Unauthorized after login** → Missing identity link
* **SAMLResponse rejected** → Wrong entityId or ACS

---

# 18. Appendix

### Reference Specifications

* OIDC Core 1.0
* OAuth 2.0
* SAML 2.0 Core
* SCIM RFC7643/7644

---
