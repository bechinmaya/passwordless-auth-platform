# Annex B — Architecture RFC

**Enterprise Authentication Platform – Detailed Architecture RFC (Google-Style)**
Package Root: `com.chinmaya.auth.passwordless`

---

# Table of Contents

* [1. Summary](#1-summary)
* [2. Problem Statement](#2-problem-statement)
* [3. Goals](#3-goals)
* [4. Non-Goals](#4-non-goals)
* [5. System Overview](#5-system-overview)
* [6. Proposed Architecture](#6-proposed-architecture)

    * [6.1 Passwordless Authentication Architecture](#61-passwordless-authentication-architecture)
    * [6.2 Identity Core Architecture](#62-identity-core-architecture)
    * [6.3 Federation Architecture](#63-federation-architecture)
    * [6.4 RBAC/ABAC Architecture](#64-rbacabac-architecture)
    * [6.5 Token Service Architecture](#65-token-service-architecture)
    * [6.6 API Gateway Architecture](#66-api-gateway-architecture)
* [7. Data Model](#7-data-model)
* [8. API Contracts](#8-api-contracts)
* [9. Deployment Topology](#9-deployment-topology)
* [10. Operational Model](#10-operational-model)
* [11. Security Model](#11-security-model)
* [12. Backward Compatibility](#12-backward-compatibility)
* [13. Alternatives Considered](#13-alternatives-considered)
* [14. Open Questions](#14-open-questions)
* [15. Decision Log](#15-decision-log)

---

# 1. Summary

This RFC proposes the architecture for a production-grade authentication platform consisting of:

* Passwordless authentication module
* Identity & user lifecycle
* SSO federation (OIDC/SAML)
* RBAC/ABAC authorization
* Token gateway
* Admin console

The architecture follows **Clean Architecture**, **Hexagonal boundaries**, **SOLID**, and **Google SRE principles**.

---

# 2. Problem Statement

Enterprises require a modern, scalable authentication solution that supports:

* Passwordless authentication
* External IdP federation
* Fine-grained authorization
* Multi-region deployment
* Zero downtime
* Strong observability
* Pluggable starter JARs

Current systems lack unified flow orchestration, standardized session/token handling, and secure identity linking.

---

# 3. Goals

* Stateless authentication flows
* Unified identity domain
* Strong security posture
* Minimal coupling between modules
* Federation-ready
* Extendable provider model
* Cloud-native + zero downtime

---

# 4. Non-Goals

* Full IAM/IAG platform replacement
* Social login UI
* Consent screens
* Built-in billing or subscription management

---

# 5. System Overview

```mermaid
flowchart TB
    API --> Passwordless
    API --> Identity
    API --> Federation
    API --> RBAC
    API --> TokenGateway

    Passwordless --> DB[(PostgreSQL)]
    Identity --> DB
    Federation --> IdP[(External IdPs)]
    Passwordless --> Redis[(Redis Cluster)]
```

---

# 6. Proposed Architecture

# 6.1 Passwordless Authentication Architecture

* Token-based magic links
* OTP (email + SMS)
* WebAuthn (FIDO2)
* Device flow
* Stateless APIs
* Session stored in DB
* User state transitions

---

# 6.2 Identity Core Architecture

* User canonical record (“source of truth”)
* Identity linking model
* Multi-factor dependency graph
* Audit trail
* Multi-tenant awareness
* Attribute store

---

# 6.3 Federation Architecture

Uses **OIDC** and **SAML 2.0**.

### Steps:

1. Redirect to IdP
2. Handle callback
3. Validate ID tokens or SAML assertions
4. Map external → internal identity
5. Issue local session + JWT

IdPs supported:

* Google
* Azure AD
* Okta
* Custom SAML

---

# 6.4 RBAC/ABAC Architecture

### RBAC:

* Roles → Permissions → Scopes
* Stored in DB
* Added to JWT at minting time

### ABAC:

* Policies defined in JSON
* Evaluated in < 3ms
* Contextual attributes:

    * tenantId
    * deviceId
    * risk score
    * resource ID

---

# 6.5 Token Service Architecture

### Responsibilities:

* JWT generation
* Refresh token management
* Key rotation (RSA/HSM)
* Introspection endpoint
* JWK publishing

### Token Format:

```
{
  "sub": "userId",
  "roles": [],
  "permissions": [],
  "scopes": [],
  "jti": "uuid",
  "iat": ...,
  "exp": ...
}
```

---

# 6.6 API Gateway Architecture

* Validates JWT tokens
* Calls introspection when necessary
* Handles rate limits
* Attaches user context to upstream requests
* Enforces RBAC (coarse-grained)

Reverse proxies supported:

* NGINX
* Envoy
* Kong
* APIGateway (cloud)

---

# 7. Data Model

Core aggregates:

* User
* Session
* MagicLinkToken
* OtpToken
* WebAuthnCredential
* IdentityProviderAccount
* Role
* Permission
* PolicyRule

Tables prefixed `v17_` as required.

---

# 8. API Contracts

### Example — Magic Link Request

```
POST /auth/v1/magic-link/request
{
  "email": "john@example.com",
  "redirectUrl": "https://app.example.com"
}
```

### Response

```
200 OK
{
  "status": "SENT"
}
```

### Example — Token Introspection

```
POST /auth/v1/token/introspect
{ "token": "..." }
```

### Response

```
{
  "active": true,
  "userId": "...",
  "roles": ["admin"],
  "permissions": ["resource.read"]
}
```

(Full API spec will be in OpenAPI.)

---

# 9. Deployment Topology

```
Region A (Primary)
   ├── App Cluster (3–10 pods)
   ├── PostgreSQL HA (1 writer, 2 readers)
   ├── Redis Cluster (3 shards)
   ├── Token Gateway Service
   ├── Federation Callback Service
   ├── Admin Console

Region B (Failover)
   ├── App Cluster (warm)
   ├── Cross-region replication
```

Supports:

* Multi-zone high availability
* Blue/Green + Canary deployments
* Real-time failover

---

# 10. Operational Model

### Monitoring (SRE)

* Prometheus metrics
* OpenTelemetry traces
* Loki/Elastic logs

### Key Signals

* login latency (p99 < 150ms)
* token minting latency (p99 < 100ms)
* OTP verification errors
* federation errors
* RBAC policy eval latency

### Alerts

* Redis saturation
* DB connection pool exhaustion
* Signing key expiration

---

# 11. Security Model

### Measures:

* No plaintext secrets
* All tokens hashed
* CSRF protection
* XSS/CSP headers
* HSTS enabled
* JWK on HTTPS only
* Continuous vulnerability scanning
* Rate limiting on all high-risk endpoints

### Threat Modeling:

* Covered under STRIDE (Annex E)

---

# 12. Backward Compatibility

### Version safety rules:

* Never break API in same major version
* Schema changes must be additive
* Token formats must remain verifiable
* Key rotation supports dual-key
* Deprecated fields removed in next major version only

---

# 13. Alternatives Considered

### Alternative 1: Monolithic Identity Service

Rejected due to lack of modularity.

### Alternative 2: External IAM providers only

Rejected because platform requires on-prem & full customization.

### Alternative 3: Token-less server-side sessions

Rejected: not scalable for distributed microservices.

---

# 14. Open Questions

* Should SCIM become a first-class module?
* Should we add adaptive authentication (risk scoring)?
* Should device trust be introduced in v1.5?
* Should federation mappings be cached for faster linking?

---

# 15. Decision Log

| Decision                    | Status   | Date       |
| --------------------------- | -------- | ---------- |
| Adopt JWT access tokens     | Approved | 2025-11-22 |
| Use PostgreSQL + Redis      | Approved | 2025-11-22 |
| Adopt Clean Architecture    | Approved | 2025-11-22 |
| Federation via OIDC + SAML  | Approved | 2025-11-23 |
| Introduce ABAC in v1        | Approved | 2025-11-23 |
| Multi-tenant identity model | Approved | 2025-11-24 |

---

# END OF ANNEX B
