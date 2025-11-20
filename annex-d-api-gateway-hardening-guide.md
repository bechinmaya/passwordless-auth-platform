# Annex D — API Gateway Hardening Guide

**Zero-Trust | High-Security | Enterprise-Grade Gateway Blueprint**
**Fully Linked / Anchor-Navigable**

---

# Table of Contents

* [1. Overview](#1-overview)
* [2. Goals & Non-Goals](#2-goals--non-goals)
* [3. Zero-Trust Architecture Model](#3-zero-trust-architecture-model)
* [4. Gateway Responsibilities](#4-gateway-responsibilities)
* [5. Request Validation Layer](#5-request-validation-layer)
* [6. Authentication Layer (JWT + mTLS + Introspection)](#6-authentication-layer-jwt--mtls--introspection)
* [7. Authorization Layer](#7-authorization-layer)
* [8. Anti-Abuse & Rate Limiting](#8-anti-abuse--rate-limiting)
* [9. WAF Protection Rules](#9-waf-protection-rules)
* [10. Cryptographic Hardening](#10-cryptographic-hardening)
* [11. API Gateway Config Examples (NGINX, Envoy, Kong)](#11-api-gateway-config-examples-nginx-envoy-kong)
* [12. Threat Model (STRIDE)](#12-threat-model-stride)
* [13. Observability Model](#13-observability-model)
* [14. Canary, Blue/Green & Traffic Shaping](#14-canary-bluegreen--traffic-shaping)
* [15. Failure Modes & Resilience Patterns](#15-failure-modes--resilience-patterns)
* [16. Recommended Deployment Topology](#16-recommended-deployment-topology)
* [17. Compliance Mapping (OWASP API Top 10 + NIST)](#17-compliance-mapping-owasp-api-top-10--nist)
* [18. Appendix](#18-appendix)

---

# 1. Overview

This guide defines how to securely deploy and operate the API Gateway that fronts:

* Passwordless auth module
* Identity service
* Token gateway
* Federation endpoints
* Admin console APIs

Gateway hardening protects:

* Authentication flows
* Token issuance
* Sensitive PII
* Federation redirects
* Rate-limited OTP endpoints

---

# 2. Goals & Non-Goals

## Goals

* Build an enterprise-grade, zero-trust API perimeter
* Enforce TLS, mTLS, JWT validation, & policy checks
* Mitigate OWASP Top 10 threats
* Provide anti-abuse protection for OTP & Magic Links
* Support multi-tenant routing & IdP-specific flows

## Non-Goals

* Internal service authorization logic
* Identity governance (covered in RBAC module)

---

# 3. Zero-Trust Architecture Model

### Core Principles

* No implicit trust—every request is authenticated & authorized
* Every internal service request must also carry authentication
* Tokens must be verifiable offline
* External and internal traffic separated

```
[ Client ] → [ Edge Gateway ] → [ Service Gateway (mTLS) ] → [ Auth/Identity/RBAC Services ]
```

---

# 4. Gateway Responsibilities

### Mandatory

* TLS termination
* JWT verification
* mTLS for internal calls
* Rate limiting
* IP reputation filters
* Federation redirect sanitization
* CORS enforcement
* Content-length limits
* Logging & trace IDs

### Optional

* Request/response transformation
* Canary traffic shifting

---

# 5. Request Validation Layer

Before authentication, the gateway must validate:

### **5.1 HTTP Hygiene Checks**

* Block unknown methods
* Reject oversized payloads (`max_body_size 1MB`)
* Enforce HTTPS redirect (HTTP → 308)
* Enforce strict MIME types

### **5.2 Prevent Open Redirect Attacks**

Magic link & SAML/OIDC redirect URLs must be validated:

Allowed if domain ∈ whitelist:

```
passwordless.magic-link.redirect-domain-whitelist
```

### **5.3 Header Enforcement**

Required:

* `X-Request-ID`
* `X-Forwarded-For`
* `X-Client-Version` (optional)

---

# 6. Authentication Layer (JWT + mTLS + Introspection)

## 6.1 External Requests → JWT Validation

Gateway must:

* Fetch JWKs from Token Gateway `/auth/jwks`
* Validate signature
* Validate exp, nbf
* Validate issuer
* Validate audience
* Validate tenantId claim

## 6.2 Internal Calls → mTLS

Between gateway and microservices:

* Mutual TLS
* Rotating certificates
* Envoy SDS or SPIRE recommended

## 6.3 Token Introspection (Optional)

For opaque refresh tokens:

```
POST /auth/introspect
```

---

# 7. Authorization Layer

Authorization uses:

* Embedded JWT roles/permissions
* RBAC service evaluation
* Tenant-specific policy rules

The gateway performs the *first-level* allow/deny before reaching the service.

---

# 8. Anti-Abuse & Rate Limiting

### OTP endpoints require strong protection:

```
/otp/email/request  
/otp/sms/request  
/magic-link/request  
/device-flow/initiate  
```

### Apply:

* Sliding window rate limits
* IP + email/phone–based throttling
* Redis counters
* Exponential cooldown after max attempts

Example:

```
Limit: 5 attempts/minute per identity  
Cooldown: 10 min after 3 consecutive failures  
```

---

# 9. WAF Protection Rules

Recommended WAF filters:

| Category        | Rules                                           |
| --------------- | ----------------------------------------------- |
| Injection       | SQLi, NoSQLi, command injection                 |
| XSS             | reflected & stored                              |
| Deserialization | block suspicious payloads                       |
| CSRF            | require SameSite cookies for any non-API flows  |
| Federation      | validate SAMLResponse size, signature algorithm |

---

# 10. Cryptographic Hardening

### TLS Requirements

* TLS 1.3 preferred
* TLS 1.2 fallback with strong ciphers

### JWT Requirements

* RS256/RS512 or ES256
* Key Rotation every 6–12 months
* Token lifetime ≤ 1 hour (access token)

### Hashing

* OTP hash: Argon2id
* Refresh tokens: SHA-256 + pepper

---

# 11. API Gateway Config Examples (NGINX, Envoy, Kong)

## 11.1 Envoy JWT Auth Example

```yaml
http_filters:
  - name: envoy.filters.http.jwt_authn
    typed_config:
      providers:
        jwt_provider:
          issuer: "https://auth.example.com"
          remote_jwks:
            http_uri:
              uri: "https://auth.example.com/auth/jwks"
              cluster: jwks_cluster
          forward: false
      rules:
        - match:
            prefix: "/auth"
          requires:
            provider_name: jwt_provider
```

---

## 11.2 NGINX Rate Limit Example

```nginx
limit_req_zone $binary_remote_addr zone=email_otp:10m rate=5r/m;
location /auth/v1/otp/email/request {
    limit_req zone=email_otp burst=3 nodelay;
}
```

---

## 11.3 Kong Example

```json
{
  "name": "jwt",
  "config": {
    "uri_param_names": ["token"],
    "claims_to_verify": ["exp", "nbf"]
  }
}
```

---

# 12. Threat Model (STRIDE)

| Category | Threat                 | Mitigation                   |
| -------- | ---------------------- | ---------------------------- |
| **S**    | Identity spoofing      | JWT validation, JWK rotation |
| **T**    | Tampering              | mTLS, WAF body validation    |
| **R**    | Repudiation            | Audit logs with trace IDs    |
| **I**    | Information disclosure | Short token TTL, PII masking |
| **D**    | DoS                    | Redis-based rate limiting    |
| **E**    | Elevation of privilege | RBAC + policy enforcement    |

---

# 13. Observability Model

### Metrics

* p99 latency
* JWT validation failures
* WAF rule matches
* Rate-limit blocks
* mTLS handshake failures

### Logs

* Federated login traces
* OTP throttles
* Error budget burn warnings

### Tracing

Inject:

* `X-Trace-ID`
* `X-Span-ID`

Export to:

* Jaeger
* Tempo
* OpenTelemetry Collector

---

# 14. Canary, Blue/Green & Traffic Shaping

### Canary Steps

```
1% → 5% → 25% → 50% → 100%
```

Criteria to advance:

* No 500 spikes
* No JWT validation anomalies
* OTP error rate < 1%

### Blue/Green

Two full gateway stacks running; switch via DNS or load balancer weight.

---

# 15. Failure Modes & Resilience Patterns

### Common Failures

* JWK fetch fails → fallback to cached keys
* Redis unavailable → degrade gracefully, fallback to stricter limits
* Federation IdP down → gateway circuits open
* OTP provider outage → failover to backup provider

---

# 16. Recommended Deployment Topology

```
[Internet]
    |
[Edge Gateway (WAF)]
    |
[API Gateway Cluster (Envoy/Kong)]
    |
[mTLS]
    |
[Auth / Identity / Federation / RBAC / Token Services]
```

* Minimum 3 gateway pods
* Redis Cluster behind rate limiting
* Dedicated JWK cluster

---

# 17. Compliance Mapping (OWASP API Top 10 + NIST)

### OWASP API Top 10 Mapping

| OWASP                                | Mitigation                         |
| ------------------------------------ | ---------------------------------- |
| API1 Broken Auth                     | Strong JWT validation, rate limits |
| API2 Broken AuthZ                    | RBAC + PDP rules                   |
| API3 Excessive Data Exposure         | Response filtering                 |
| API4 Lack of Resources & Rate Limits | Redis throttling                   |
| API7 Security Misconfig              | TLS 1.3, hardened configs          |

### NIST 800-63 Mapping

* AAL2 compliance via WebAuthn
* Federation via OIDC/SAML
* Token security levels defined

---

# 18. Appendix

### Recommended Tools

* **Envoy Proxy**
* **Kong Gateway**
* **Traefik Enterprise**
* **Cloudflare API Gateway**

### Further Reading

* NIST 800-63-3
* OWASP API Security Top 10
* Google BeyondCorp Zero-Trust

---
