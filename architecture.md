# Architecture Overview

**Passwordless Authentication Module**
Java • Spring Boot • PostgreSQL • Modular • Clean Architecture • SOLID

This document describes the **high-level architecture**, **module structure**, **component interactions**, and **extensibility model** of the passwordless authentication system.

---

# 1. Architectural Goals

### ✔ Pluggable

Should work in *any* Spring Boot app via the starter JAR.

### ✔ Clean & Modular

Strict separation of concerns across:

* Core domain
* Persistence
* API layer
* Providers
* Starter auto-configuration

### ✔ Enterprise Scale

Supports high throughput authentication (OTP, magic links, device flow, WebAuthn).

### ✔ Extensible

New providers (WhatsApp OTP, Push Auth, FaceID, etc.) should be addable without modifying core code.

### ✔ Secure

Rate limiting, token hashing, replay protection, audit logs.

---

# 2. High-Level Architecture Diagram (Component View)

```mermaid
flowchart TD

    subgraph HostApp[Host Spring Boot Application]
        AppControllers
        AppBusinessLogic
    end

    subgraph Starter[passwordless-auth-starter]
        AutoConfig --> Wiring[Bean Wiring & Provider Injection]
    end
    
    subgraph API[passwordless-auth-api]
        AuthController
        DTOs
    end

    subgraph Core[passwordless-auth-core]
        DomainModels
        AuthService
        TokenGenerator
        RateLimitChecker
        EventPublisher
    end

    subgraph Providers[passwordless-auth-providers]
        EmailProvider
        SMSProvider
        MagicLinkProvider
        WebAuthnProvider
        DeviceFlowProvider
    end

    subgraph Persistence[passwordless-auth-persistence]
        Entities
        Repositories
        JPA
    end

    HostApp --> Starter
    Starter --> API
    API --> Core
    Core --> Providers
    Core --> Persistence
```
![High-Level Architecture(Component View)](./docs/images/auth_high-level-architecture.png)

---

# 3. Multi-Module Layout

Each module adheres to clean architecture boundaries:

```
passwordless-auth/
│
├── passwordless-auth-core/          # Business logic + domain (independent of Spring)
├── passwordless-auth-persistence/   # Repositories, JPA entities, PostgreSQL schema
├── passwordless-auth-providers/     # Email/SMS/WebAuthn/DeviceFlow implementations
├── passwordless-auth-api/           # REST controllers + DTOs
└── passwordless-auth-starter/       # Auto-configuration entry point
```

---

# 4. Clean Architecture Layering

```mermaid
flowchart LR

UI["API Layer (Controllers)"] --> CORE["Core Domain / Business Logic"]
CORE --> PERSIST["Persistence Layer"]
CORE --> PROV["Provider Layer"]

style CORE fill:#f2f2f2,stroke:#000
```
![Clean Architecture Layering](./docs/images/auth_clean_architecture_layering.png)

### Layer Responsibilities

| Layer           | Responsibilities                                      |
| --------------- | ----------------------------------------------------- |
| **API Layer**   | HTTP interfaces, request validation, response mapping |
| **Core Domain** | Business logic, token generation, flows, rules        |
| **Providers**   | Email/SMS sending, WebAuthn, Magic Link delivery      |
| **Persistence** | Database CRUD, JPA entities, repo abstraction         |
| **Starter**     | Auto-config, wiring, override capabilities            |

---

# 5. Package Structure

Root package:

```
com.chinmaya.auth.passwordless
```

### Breakdown:

```
core/
  domain/
  service/
  events/

persistence/
  entity/
  repository/
  mapper/

api/
  controller/
  dto/

providers/
  email/
  sms/
  magiclink/
  webauthn/
  deviceflow/

starter/
  autoconfigure/
```

---

# 6. Authentication Flow Architecture

## 6.1 Magic Link Authentication

```mermaid
sequenceDiagram
  participant C as Client
  participant API as Auth API
  participant S as Core Service
  participant P as Provider (Email)
  participant DB as PostgreSQL

  C->>API: Request Magic Link
  API->>S: generateMagicLink(user)
  S->>DB: Insert magic link token (hashed)
  S->>P: sendEmail(link)
  C->>API: Click Magic Link
  API->>S: verifyMagicLink(token)
  S->>DB: Validate token + consume
  S->>API: Auth Success (Session Created)
```

---

## 6.2 Email OTP Authentication

```mermaid
sequenceDiagram
  participant C as Client
  participant API as Auth API
  participant S as Core Service
  participant P as EmailProvider
  participant DB as PostgreSQL

  C->>API: Request Email OTP
  API->>S: generateOtp()
  S->>DB: Store hashed OTP
  S->>P: send OTP
  C->>API: Verify OTP
  API->>S: validateOtp()
  S->>DB: Increment attempts / validate
  S->>API: Auth Success
```

---

# 7. Provider Extension Model

### Providers follow strategy pattern:

```java
public interface OtpSender {
    void send(String destination, String message);
}
```

To add WhatsApp OTP:

1. Create implementation in host app:

```java
public class WhatsAppOtpSender implements OtpSender { ... }
```

2. Register via properties:

```yaml
passwordless:
  otp:
    provider-bean: whatsappOtpSender
```

No core code changes needed.

---

# 8. Auto-Configuration Architecture

### `passwordless-auth-starter` exposes:

```
org.springframework.boot.autoconfigure.AutoConfiguration.imports
    → PasswordlessAuthAutoConfiguration
```

### Auto-config responsibilities:

* Register all core services
* Register default providers (Email/SMS)
* Enable conditional overrides
* Register controller beans
* Connect persistence entities

### Patterns used:

* ConditionalOnMissingBean
* ConditionalOnProperty
* AutoConfigurationPackage

---

# 9. Database Integration Architecture

The persistence module handles:

* JPA Entities → `auth_` table naming
* Spring Data Repositories
* Token hashing + secure storage
* Indexing & partition suggestions

Core domain never depends on database framework (clean architecture rule).

---

# 10. Session Architecture

Sessions are created after successful authentication (any method):

* Stored in `auth_session`
* Supports refresh tokens
* Device tracking + user agent fingerprint
* Stateless token support optional (signed JWT)

---

# 11. Observability Architecture

Tools included:

* Structured audit logs (`auth_audit_log`)
* Login attempt logs
* Rate-limit counters
* Spring Boot Actuator metrics (optional)

---

# 12. Deployment Architecture

Horizontally scalable deployment:

```
[ Load Balancer ]
      |
[ Multiple App Nodes ]
      |
[ PostgreSQL Cluster ]  ← partition-ready
      |
[ Redis ] (optional for rate limiting / OTP counters)
```

Supports:

* Zero shared session state (stateless tokens)
* Centralized DB for tokens
* Optionally Redis for distributed counters

---

# 13. Security Architecture

Security strategies include:

* Hashed OTPs and magic links
* One-time token consumption
* IP + device fingerprinting for risk scoring
* Optional HMAC-signed tokens
* Rate limits on attempts
* Audit trail for every event

Full threat model in `security.md`.

---

# 14. Summary

This architecture:

* Ensures high scalability
* Enables plug-and-play integration
* Futures-proof with provider extensibility
* Enforces strict separation of concerns
* Supports multiple passwordless authentication methods
* Delivers a secure enterprise-grade system

All remaining documents (DDL, API spec, LLD) build on this architecture.

---
