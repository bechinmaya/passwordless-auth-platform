# Module Design

**Passwordless Authentication Module – Clean Architecture & SOLID Design**
Package Root: `com.chinmaya.auth.passwordless`

This document explains the internal design of the passwordless authentication system, including module boundaries, dependency rules, SOLID application, extensibility, and auto-configuration structure.

---

# 1. Objectives

The module is designed to:

### ✔ Be fully pluggable

Drop-in starter JAR that “just works” with any Spring Boot 3.2+ application.

### ✔ Follow Clean Architecture

Strict separation between domain, use cases, adapters, frameworks.

### ✔ Enforce SOLID principles

Every part of the system is interface-driven and open for extension.

### ✔ Support extensibility

You can plug in custom OTP senders, magic link transport, storage adapters, rate limiters, etc.

### ✔ Be production-grade

Horizontal scaling, hybrid token model, secure design, auditability.

---

# 2. High-Level Component Model

```mermaid
flowchart RL

    API["API Layer (Controllers)"] --> SERVICE["Core Services (Use Cases)"]
    SERVICE --> DOMAIN["Domain Models"]
    SERVICE --> PROVIDERS["Provider Layer (Email, SMS, WebAuthn, MagicLink)"]
    SERVICE --> PERSIST["Persistence Layer (JPA, Repos)"]
    STARTER["AutoConfiguration"] --> API
    STARTER --> SERVICE
    STARTER --> PROVIDERS
    STARTER --> PERSIST
```

---

# 3. Module Breakdown

The repository is structured into clear modules:

```
passwordless-auth/
│
├── passwordless-auth-core/
│   ├── domain/
│   ├── service/
│   └── events/
│
├── passwordless-auth-persistence/
│   ├── entity/
│   ├── repository/
│   └── mapper/
│
├── passwordless-auth-providers/
│   ├── email/
│   ├── sms/
│   ├── magiclink/
│   ├── webauthn/
│   └── deviceflow/
│
├── passwordless-auth-api/
│   ├── controller/
│   ├── dto/
│   └── exception/
│
└── passwordless-auth-starter/
    └── autoconfigure/
```

---

# 4. Package-by-Feature Structure

All modules share the same root:

```
com.chinmaya.auth.passwordless
```

## 4.1 Core Module

```
core/
  domain/
    User
    Session
    MagicLinkToken
    OtpToken
    WebAuthnCredential
    DeviceFlow
  service/
    MagicLinkService
    OtpService
    WebAuthnService
    DeviceFlowService
    SessionService
    RateLimitService
  events/
    LoginSuccessEvent
    LoginFailureEvent
    OtpRequestedEvent
```

## 4.2 Persistence Module

```
persistence/
  entity/
    UserEntity
    MagicLinkEntity
    EmailOtpEntity
    SmsOtpEntity
    WebAuthnCredentialEntity
    SessionEntity
    AuditLogEntity
  repository/
    UserRepository
    MagicLinkRepository
    OtpRepository
    SessionRepository
  mapper/
    DomainToEntityMapper
    EntityToDomainMapper
```

## 4.3 API Module

```
api/
  controller/
    MagicLinkController
    OtpController
    WebAuthnController
    DeviceFlowController
    SessionController
  dto/
  exception/
    ApiErrorHandler
```

## 4.4 Providers Module

```
providers/
  email/
    EmailSender (interface)
    DefaultEmailSender
  sms/
    SmsSender (interface)
    DefaultSmsSender
  magiclink/
    MagicLinkGenerator
  webauthn/
    WebAuthnOperations
  deviceflow/
    DeviceFlowStore (interface)
```

## 4.5 Starter Module

```
starter/
  autoconfigure/
    PasswordlessAuthAutoConfiguration
    ProviderAutoConfiguration
    ApiAutoConfiguration
```

---

# 5. Dependency Rules

### ✔ Allowed Dependencies:

| Module      | Can depend on                 |
| ----------- | ----------------------------- |
| API         | Core                          |
| Core        | Nothing (pure Java)           |
| Providers   | Core (interfaces)             |
| Persistence | Core (domain models)          |
| Starter     | API + Providers + Persistence |

### ❌ Forbidden:

* Core cannot depend on Spring
* Core cannot depend on persistence
* Providers cannot depend on controllers
* Persistence cannot depend on API
* Starter cannot contain business logic

This keeps the architecture clean and testable.

---

# 6. Clean Architecture Mapping

```mermaid
flowchart TB

    Entity["Domain Models"]:::layer1
    UseCases["Use Case Services"]:::layer2
    InterfaceAdapters["Controllers + Providers + Repositories"]:::layer3
    Framework["Starter + Spring Boot + JPA"]:::layer4

classDef layer1 fill:#fff3,stroke:#000
classDef layer2 fill:#d9edf7,stroke:#000
classDef layer3 fill:#fcf8e3,stroke:#000
classDef layer4 fill:#f2dede,stroke:#000
```

### **Entities → Domain**

Pure Java classes, immutable where possible.

### **Use Cases → Core Services**

Orchestrate flows (OTP validation, magic link verification).

### **Interface Adapters**

All I/O (API, DB, Providers).

### **Framework**

Spring Boot starter auto-configuration, JPA, HTTP wiring.

---

# 7. SOLID Principles Applied

## 7.1 Single Responsibility Principle (SRP)

* OTP services only generate/validate OTP
* Magic Link service only handles magic link flows
* TokenSigner only signs JWT tokens
* Mapper classes do only mapping

## 7.2 Open Closed Principle (OCP)

* Add new OTP provider (WhatsAppOtpSender)
* Add new magic link generator
* Add new hashing strategy
* Override components via Spring properties

Core code remains unchanged.

## 7.3 Liskov Substitution Principle (LSP)

Default providers can be replaced by any custom implementation:

```java
public class MySmsSender implements SmsSender { ... }
```

## 7.4 Interface Segregation Principle (ISP)

Fine-grained provider interfaces:

* `EmailSender`
* `SmsSender`
* `MagicLinkGenerator`
* `DeviceFlowStore`
* `TokenSigner`

No fat interfaces.

## 7.5 Dependency Inversion Principle (DIP)

Core depends on abstractions, not implementations:

```java
public class OtpService {
    private final OtpRepository repo;
    private final OtpSender sender;
}
```

---

# 8. Provider Extensibility Model

Each provider has its own interface.
Example:

### OTP Email Sender

```java
public interface EmailSender {
    void sendEmail(String to, String subject, String body);
}
```

Host app can override:

```yaml
passwordless:
  email:
    provider-bean: myEmailSender
```

Same pattern applies to:

* SMS
* Magic Link
* WebAuthn operations
* Device Flow store
* Token signer
* Rate limiter

---

# 9. Auto-Configuration Design (Spring Boot 3.2+)

### Auto-config registration

`passwordless-auth-starter/src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`

```
com.chinmaya.auth.passwordless.starter.autoconfigure.PasswordlessAuthAutoConfiguration
com.chinmaya.auth.passwordless.starter.autoconfigure.ProviderAutoConfiguration
com.chinmaya.auth.passwordless.starter.autoconfigure.ApiAutoConfiguration
```

### Auto-Config Example

```java
@AutoConfiguration
@EnableConfigurationProperties(PasswordlessProperties.class)
public class PasswordlessAuthAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public MagicLinkService magicLinkService(
            MagicLinkRepository repo,
            MagicLinkGenerator generator
    ) {
        return new MagicLinkService(repo, generator);
    }
}
```

Features:

* ConditionalOnMissingBean
* ConditionalOnProperty
* Auto-detected dependencies
* Overridable providers

---

# 10. Security Integration Design

Security components are interface-driven:

```
security/
  TokenSigner
  TokenVerifier
  TokenHasher
  RateLimiter
```

JWT Signer Example:

```java
public interface TokenSigner {
    String sign(AccessTokenPayload payload);
}
```

Default implementation uses:

* Private key or HMAC
* 1-hour expiry
* JTI for replay protection
* Device fingerprint binding (optional)

---

# 11. Event Model

Events help host apps integrate with login flows:

```
LoginSuccessEvent
LoginFailureEvent
OtpRequestedEvent
MagicLinkSentEvent
```

Published via Spring ApplicationEventPublisher.

---

# 12. Module Interaction Diagram

```mermaid
sequenceDiagram
    participant API
    participant Core
    participant Providers
    participant DB
    participant Starter

    API->>Core: validateOtp()
    Core->>DB: load hashed OTP
    Core->>Providers: notify (email/sms/webhook)
    Core->>DB: create session entity
    Core->>Starter: generate JWT access token
    API->>Client: accessToken + refreshToken
```

---

# 13. Summary

This module is:

* **Clean Architecture Compliant**
* **Fully SOLID**
* **Highly Extensible**
* **Auto-Configurable**
* **Interface-Driven**
* **Production Ready**

It provides a rigorous foundation for passwordless authentication with modern Spring Boot applications.

---
