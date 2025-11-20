# Low-Level Design (LLD)

**Passwordless Authentication Module – Hybrid Detail**
Package Root: `com.chinmaya.auth.passwordless`

This LLD describes the class structures, key interfaces, important method signatures, DTOs, exception models, provider abstractions, token services, and auto-config wiring.

Only the **important** method signatures are included (Hybrid Model C).

---

# 1. CLASS DIAGRAM (Mermaid UML)

```mermaid
classDiagram

class MagicLinkService {
  +createMagicLink(email)
  +verifyMagicLink(token)
}

class OtpService {
  +sendEmailOtp(email)
  +verifyEmailOtp(email, otp)
  +sendSmsOtp(phone)
  +verifySmsOtp(phone, otp)
}

class SessionService {
  +createSession(userId, deviceInfo)
  +refreshSession(refreshToken)
  +logout(refreshToken)
  +logoutAll(userId)
}

class WebAuthnService {
  +beginRegistration(userId)
  +completeRegistration(payload)
  +beginAuthentication(email)
  +completeAuthentication(payload)
}

class DeviceFlowService {
  +initiate()
  +poll(deviceCode)
  +approve(userId, deviceCode)
}

class TokenSigner {
  <<interface>>
  +sign(payload)
}

class TokenVerifier {
  <<interface>>
  +verify(jwt)
}

class EmailSender {
  <<interface>>
  +sendEmail(to, subject, body)
}

class SmsSender {
  <<interface>>
  +sendSms(phone, message)
}

class MagicLinkGenerator {
  <<interface>>
  +generate(url)
}
```

---

# 2. CORE MODULE (Domain + Services)

Package:
`com.chinmaya.auth.passwordless.core`

---

## 2.1 Domain Models

### **User**

```java
class User {
    UUID id;
    String email;
    String phone;
    String displayName;
}
```

### **MagicLinkToken**

```java
class MagicLinkToken {
    UUID id;
    UUID userId;
    String tokenHash;
    Instant expiresAt;
}
```

### **OtpToken**

```java
class OtpToken {
    UUID id;
    UUID userId;
    String otpHash;
    int attempts;
    Instant expiresAt;
}
```

### **Session**

```java
class Session {
    UUID id;
    UUID userId;
    String refreshTokenHash;
    Instant expiresAt;
    boolean active;
}
```

### **WebAuthnCredential**

```java
class WebAuthnCredential {
    UUID id;
    UUID userId;
    byte[] credentialId;
    byte[] publicKey;
}
```

---

# 3. CORE SERVICES (IMPORTANT METHODS)

Package:
`com.chinmaya.auth.passwordless.core.services`

---

## 3.1 MagicLinkService

```java
public class MagicLinkService {

    public void createMagicLink(String email);

    public AuthSession verifyMagicLink(String token);
}
```

---

## 3.2 OtpService

```java
public class OtpService {

    public void sendEmailOtp(String email);

    public AuthSession verifyEmailOtp(String email, String otp);

    public void sendSmsOtp(String phone);

    public AuthSession verifySmsOtp(String phone, String otp);
}
```

---

## 3.3 SessionService

```java
public class SessionService {

    public AuthTokens createSession(UUID userId, DeviceInfo deviceInfo);

    public AuthTokens refreshSession(String refreshToken);

    public void logout(String refreshToken);

    public void logoutAll(UUID userId);
}
```

---

## 3.4 WebAuthnService

```java
public class WebAuthnService {

    public RegistrationChallenge beginRegistration(UUID userId);

    public void completeRegistration(WebAuthnRegistrationPayload payload);

    public AuthenticationChallenge beginAuthentication(String email);

    public AuthSession completeAuthentication(WebAuthnAuthPayload payload);
}
```

---

## 3.5 DeviceFlowService

```java
public class DeviceFlowService {

    public DeviceInitResponse initiate();

    public DeviceFlowStatus poll(String deviceCode);

    public AuthSession approve(UUID userId, String deviceCode);
}
```

---

## 3.6 RateLimitService

```java
public class RateLimitService {
    public void validateRate(String key, int limitPerMinute);
}
```

---

# 4. PROVIDER INTERFACES

Package:
`com.chinmaya.auth.passwordless.providers`

---

## 4.1 EmailSender

```java
public interface EmailSender {
    void sendEmail(String to, String subject, String body);
}
```

---

## 4.2 SmsSender

```java
public interface SmsSender {
    void sendSms(String phone, String message);
}
```

---

## 4.3 MagicLinkGenerator

```java
public interface MagicLinkGenerator {
    String generateMagicLink(String token, String redirectUrl);
}
```

---

## 4.4 TokenSigner / TokenVerifier

```java
public interface TokenSigner {
    String sign(AccessTokenPayload payload);
}

public interface TokenVerifier {
    AccessTokenPayload verify(String jwt);
}
```

---

## 4.5 DeviceFlowStore

```java
public interface DeviceFlowStore {
    void save(DeviceFlow flow);
    Optional<DeviceFlow> findByDeviceCode(String deviceCode);
    void markApproved(String deviceCode, UUID userId);
}
```

---

# 5. PERSISTENCE LAYER (Entities + Repositories)

Package:
`com.chinmaya.auth.passwordless.persistence`

---

## 5.1 Entities

Example:

```java
@Entity
@Table(name = "auth_magic_link")
class MagicLinkEntity {
    @Id UUID id;
    UUID userId;
    String tokenHash;
    Instant expiresAt;
}
```

---

## 5.2 Repositories

### MagicLinkRepository

```java
public interface MagicLinkRepository {
    void save(MagicLinkToken token);
    Optional<MagicLinkToken> findByTokenHash(String hash);
    void markUsed(UUID id);
}
```

---

### OtpRepository

```java
public interface OtpRepository {
    void saveEmailOtp(OtpToken otp);
    Optional<OtpToken> loadActiveEmailOtp(UUID userId);
    void incrementAttempts(UUID otpId);
}
```

---

### SessionRepository

```java
public interface SessionRepository {
    void save(Session session);
    Optional<Session> findByRefreshTokenHash(String hash);
    void deactivate(UUID id);
    void deactivateAll(UUID userId);
}
```

---

# 6. DTO MODELS (API Layer)

Package:
`com.chinmaya.auth.passwordless.api.dto`

---

## 6.1 Magic Link DTOs

```java
public record MagicLinkRequest(String email, String redirectUrl) {}
public record MagicLinkVerifyRequest(String token) {}
```

---

## 6.2 OTP DTOs

```java
public record EmailOtpRequest(String email) {}
public record EmailOtpVerifyRequest(String email, String otp) {}
```

---

## 6.3 Session Tokens

```java
public record AuthTokens(
    String accessToken,
    String refreshToken,
    long expiresIn
) {}
```

---

## 6.4 Device Flow

```java
public record DeviceInitResponse(
    String deviceCode,
    String userCode,
    String verificationUrl,
    long expiresIn
) {}
```

---

# 7. EXCEPTIONS

Package:
`com.chinmaya.auth.passwordless.api.exception`

```java
class OtpExpiredException extends RuntimeException {}
class InvalidOtpException extends RuntimeException {}
class MagicLinkExpiredException extends RuntimeException {}
class TokenInvalidException extends RuntimeException {}
class RateLimitExceededException extends RuntimeException {}
```

Controller advice:

```java
@RestControllerAdvice
public class ApiErrorHandler { ... }
```

---

# 8. STARTER AUTO-CONFIGURATION

Package:
`com.chinmaya.auth.passwordless.starter.autoconfigure`

---

## 8.1 PasswordlessAuthAutoConfiguration

```java
@AutoConfiguration
@EnableConfigurationProperties(PasswordlessProperties.class)
public class PasswordlessAuthAutoConfiguration {

    @Bean @ConditionalOnMissingBean
    public MagicLinkService magicLinkService(...) { ... }

    @Bean @ConditionalOnMissingBean
    public OtpService otpService(...) { ... }

    @Bean @ConditionalOnMissingBean
    public SessionService sessionService(...) { ... }
}
```

---

## 8.2 ProviderAutoConfiguration

```java
@AutoConfiguration
public class ProviderAutoConfiguration {

    @Bean @ConditionalOnMissingBean
    public EmailSender emailSender() {
        return new DefaultEmailSender();
    }

    @Bean @ConditionalOnMissingBean
    public SmsSender smsSender() {
        return new DefaultSmsSender();
    }
}
```

---

# 9. TOKEN STRUCTURE

### Access Token Payload

```java
record AccessTokenPayload(
    UUID userId,
    Instant issuedAt,
    Instant expiresAt,
    String deviceId,
    String jti
) {}
```

### Refresh Token

Opaque token stored in DB:

```
refresh_<uuid>
```

---

# 10. SUMMARY

This LLD defines:

* Class diagrams
* Domain models
* Core services
* Provider interfaces
* Persistent entities
* DTOs
* Exceptions
* Auto-config wiring
* Token model

It serves as an actionable blueprint for building the passwordless authentication module.

---
