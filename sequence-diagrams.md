# Sequence Diagrams

**Passwordless Authentication Module – End-to-End Flow Sequences**
Base Path: `/auth/v1`

This document contains end-to-end sequence diagrams for all passwordless authentication flows:

* Magic Link Login
* Email OTP Login
* SMS OTP Login
* WebAuthn Registration
* WebAuthn Authentication
* Device Flow
* Session Refresh
* Logout

All diagrams use **Mermaid** and are GitHub/Markdown compatible.

---

# 1. Magic Link Login Flow

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant S as MagicLinkService
    participant R as MagicLinkRepository
    participant E as EmailSender
    participant SE as SessionService

    U->>API: POST /magic-link/request (email)
    API->>S: createMagicLink(email)
    S->>R: save MagicLinkToken(hash, expiry)
    S->>E: sendEmail(magic-link-url)
    U->>API: POST /magic-link/verify (token)
    API->>S: verifyMagicLink(token)
    S->>R: find token by hash
    S->>SE: createSession(userId)
    SE-->>API: JWT + RefreshToken
    API-->>U: Login Success
```

---

# 2. Email OTP Login Flow

## 2.1 Request OTP

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant O as OtpService
    participant R as OtpRepository
    participant E as EmailSender

    U->>API: POST /otp/email/request
    API->>O: sendEmailOtp(email)
    O->>R: save OTP hash + expiry
    O->>E: sendEmail(OTP)
    API-->>U: OTP Sent
```

## 2.2 Verify OTP

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant O as OtpService
    participant R as OtpRepository
    participant S as SessionService

    U->>API: POST /otp/email/verify
    API->>O: verifyEmailOtp(email, otp)
    O->>R: load OTP hash and attempts
    O->>R: incrementAttempts
    O->>O: validate hash, expiry, attemptLimit
    O->>S: createSession(userId)
    S-->>API: JWT + RefreshToken
    API-->>U: Login Success
```

---

# 3. SMS OTP Login Flow

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant O as OtpService
    participant R as OtpRepository
    participant S as SmsSender
    participant SE as SessionService

    U->>API: POST /otp/sms/request
    API->>O: sendSmsOtp(phone)
    O->>R: save OTP hash
    O->>S: sendSms(OTP)
    API-->>U: OTP Sent

    U->>API: POST /otp/sms/verify
    API->>O: verifySmsOtp(phone, otp)
    O->>R: load OTP
    O->>R: incrementAttempts
    O->>O: validate OTP
    O->>SE: createSession(userId)
    SE-->>API: JWT + RefreshToken
    API-->>U: Login Success
```

---

# 4. WebAuthn Registration Flow

## Step 1: Begin Registration

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant W as WebAuthnService
    participant R as CredentialRepository

    U->>API: POST /webauthn/register/begin
    API->>W: beginRegistration(userId)
    W->>W: generateChallenge()
    W-->>API: challenge + user info
    API-->>U: challenge (PublicKeyCredentialCreationOptions)
```

## Step 2: Complete Registration

```mermaid
sequenceDiagram
    participant U as User (Browser)
    participant API as Auth API
    participant W as WebAuthnService
    participant R as CredentialRepository

    U->>API: POST /webauthn/register/complete
    API->>W: completeRegistration(payload)
    W->>W: verify attestationObject + clientDataJSON
    W->>R: save credential(publicKey, credentialId, user)
    API-->>U: Registration Success
```

---

# 5. WebAuthn Authentication Flow

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant W as WebAuthnService
    participant R as CredentialRepository
    participant SE as SessionService

    U->>API: POST /webauthn/login/begin
    API->>W: beginAuthentication(email)
    W->>R: load credentials
    W-->>API: challenge + allowed credentials
    API-->>U: challenge

    U->>API: POST /webauthn/login/complete
    API->>W: completeAuthentication(payload)
    W->>W: verify signature + authData
    W->>SE: createSession(userId)
    SE-->>API: accessToken + refreshToken
    API-->>U: Login Success
```

---

# 6. Device Flow (QR Code / TV Login)

```mermaid
sequenceDiagram
    participant D as Device
    participant U as User (Mobile)
    participant API as Auth API
    participant DF as DeviceFlowService
    participant SE as SessionService

    D->>API: POST /device-flow/initiate
    API->>DF: initiate()
    DF-->>API: deviceCode + userCode + verificationUrl
    API-->>D: Display QR + Code

    U->>API: POST /device-flow/approve
    API->>DF: approve(userId, deviceCode)

    D->>API: POST /device-flow/poll
    API->>DF: poll(deviceCode)
    DF->>SE: createSession(userId)
    SE-->>API: accessToken + refreshToken
    API-->>D: Login Success
```

---

# 7. Session Refresh Flow

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Auth API
    participant SE as SessionService
    participant R as SessionRepository

    C->>API: POST /session/refresh (refreshToken)
    API->>SE: refreshSession(refreshToken)
    SE->>R: findByRefreshTokenHash(hash)
    SE->>SE: validate expiry
    SE->>SE: create new accessToken
    API-->>C: new JWT access token
```

---

# 8. Logout Flow (Single Device)

```mermaid
sequenceDiagram
    participant C as Client
    participant API as Auth API
    participant SE as SessionService
    participant R as SessionRepository

    C->>API: POST /session/logout
    API->>SE: logout(refreshToken)
    SE->>R: deactivate(refreshTokenHash)
    API-->>C: Session Revoked
```

---

# 9. Logout All Devices

```mermaid
sequenceDiagram
    participant U as User
    participant API as Auth API
    participant SE as SessionService
    participant R as SessionRepository

    U->>API: POST /session/logout-all
    API->>SE: logoutAll(userId)
    SE->>R: deactivateAll(userId)
    API-->>U: All Sessions Revoked
```

---

# 10. Summary

These diagrams represent:

* End-to-end authentication behavior
* All supported flows
* Provider interactions
* DB and session relationships
* Token lifecycle

They serve as a blueprint for implementing, debugging, and extending the passwordless system.

---
