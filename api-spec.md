# API Specification

**Passwordless Authentication Module – REST API**
Base Path: **`/auth/v1`**
Token Model: **Hybrid (JWT Access Token + Opaque Refresh Token)**

This document defines all authentication-related REST endpoints exposed by the Passwordless Authentication Module.

---

# 1. Conventions

### Content-Type

```
application/json
```

### Authentication

* Protected endpoints require JWT Access Token via:

```
Authorization: Bearer <access_token>
```

### Token Model

* **Access Token**: JWT (stateless, short-lived)
* **Refresh Token**: Opaque (DB-stored, revocable)

### Standard Success Envelope

```json
{
  "status": "success",
  "data": { ... }
}
```

### Standard Error Envelope

```json
{
  "status": "error",
  "error": {
    "code": "OTP_EXPIRED",
    "message": "OTP has expired"
  }
}
```

---

# 2. MAGIC LINK LOGIN

## 2.1 Request Magic Link

**POST** `/auth/v1/magic-link/request`

### Request

```json
{
  "email": "user@example.com",
  "redirectUrl": "https://app.example.com/login/callback"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "message": "Magic link sent to email"
  }
}
```

---

## 2.2 Verify Magic Link

**POST** `/auth/v1/magic-link/verify`

### Request

```json
{
  "token": "<magic_link_token>"
}
```

### Response (Session Created)

```json
{
  "status": "success",
  "data": {
    "accessToken": "<jwt>",
    "refreshToken": "refresh_02a4144e-16d7",
    "expiresIn": 3600
  }
}
```

---

# 3. EMAIL OTP LOGIN

## 3.1 Request Email OTP

**POST** `/auth/v1/otp/email/request`

### Request

```json
{
  "email": "user@example.com"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "message": "OTP sent to email"
  }
}
```

---

## 3.2 Verify Email OTP

**POST** `/auth/v1/otp/email/verify`

### Request

```json
{
  "email": "user@example.com",
  "otp": "478293"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "accessToken": "<jwt>",
    "refreshToken": "refresh_d83afc61",
    "expiresIn": 3600
  }
}
```

---

# 4. SMS OTP LOGIN

## 4.1 Request SMS OTP

**POST** `/auth/v1/otp/sms/request`

### Request

```json
{
  "phone": "+918888888888"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "message": "OTP sent via SMS"
  }
}
```

---

## 4.2 Verify SMS OTP

**POST** `/auth/v1/otp/sms/verify`

### Request

```json
{
  "phone": "+918888888888",
  "otp": "589224"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "accessToken": "<jwt>",
    "refreshToken": "refresh_b1799ed3",
    "expiresIn": 3600
  }
}
```

---

# 5. WEBAUTHN (FIDO2)

## 5.1 Begin Registration

**POST** `/auth/v1/webauthn/register/begin`

### Request

```json
{
  "userId": "9c5407dc-4baf-4a6a-91ff-bd76e4c85dd4"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "challenge": "base64challenge",
    "rp": { "name": "Passwordless Auth" },
    "user": {
      "id": "base64userid",
      "name": "user@example.com"
    }
  }
}
```

---

## 5.2 Complete Registration

**POST** `/auth/v1/webauthn/register/complete`

### Request

```json
{
  "userId": "uuid",
  "credential": {
    "id": "base64id",
    "rawId": "base64id",
    "response": {
      "clientDataJSON": "...",
      "attestationObject": "..."
    }
  }
}
```

### Response

```json
{
  "status": "success",
  "data": { "message": "WebAuthn credential registered" }
}
```

---

## 5.3 Begin Authentication

**POST** `/auth/v1/webauthn/login/begin`

### Request

```json
{
  "email": "user@example.com"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "challenge": "base64challenge",
    "allowCredentials": [
      {
        "id": "base64cred",
        "type": "public-key"
      }
    ]
  }
}
```

---

## 5.4 Complete Authentication

**POST** `/auth/v1/webauthn/login/complete`

### Request

```json
{
  "credential": {
    "id": "base64id",
    "rawId": "base64id",
    "response": {
      "clientDataJSON": "...",
      "authenticatorData": "...",
      "signature": "...",
      "userHandle": "..."
    }
  }
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "accessToken": "<jwt>",
    "refreshToken": "refresh_e1198aa2",
    "expiresIn": 3600
  }
}
```

---

# 6. DEVICE FLOW (QR-BASED LOGIN)

## 6.1 Initiate Device Flow

**POST** `/auth/v1/device-flow/initiate`

### Response

```json
{
  "status": "success",
  "data": {
    "deviceCode": "device_82e9fa99",
    "userCode": "KJHT-2345",
    "verificationUrl": "https://app.example.com/device",
    "expiresIn": 600
  }
}
```

---

## 6.2 Poll Device Flow

**POST** `/auth/v1/device-flow/poll`

### Request

```json
{
  "deviceCode": "device_82e9fa99"
}
```

### Response (Authenticated)

```json
{
  "status": "success",
  "data": {
    "accessToken": "<jwt>",
    "refreshToken": "refresh_012bb2fd",
    "expiresIn": 3600
  }
}
```

---

# 7. SESSION MANAGEMENT

## 7.1 Refresh Access Token

**POST** `/auth/v1/session/refresh`

### Request

```json
{
  "refreshToken": "refresh_xxxxx"
}
```

### Response

```json
{
  "status": "success",
  "data": {
    "accessToken": "<new_jwt>",
    "expiresIn": 3600
  }
}
```

---

## 7.2 Logout

**POST** `/auth/v1/session/logout`

### Request

```json
{
  "refreshToken": "refresh_xxxxx"
}
```

### Response

```json
{
  "status": "success",
  "data": { "message": "Session revoked" }
}
```

---

## 7.3 Logout All Devices

**POST** `/auth/v1/session/logout-all`

### Request

```json
{
  "userId": "uuid"
}
```

### Response

```json
{
  "status": "success",
  "data": { "message": "All sessions revoked" }
}
```

---

# 8. USER INFO API

## 8.1 Get Profile (Protected)

**GET** `/auth/v1/user/profile`

Headers:

```
Authorization: Bearer <access_token>
```

### Response

```json
{
  "status": "success",
  "data": {
    "userId": "uuid",
    "email": "user@example.com",
    "phone": "+918888888888",
    "displayName": "John Doe"
  }
}
```

---

# 9. RATE LIMIT RESPONSE

### Example

```json
{
  "status": "error",
  "error": {
    "code": "RATE_LIMIT_EXCEEDED",
    "message": "Too many OTP attempts. Try again later.",
    "retryAfterSeconds": 120
  }
}
```

---

# 10. ERROR CODES

| Code                | Meaning                    |
| ------------------- | -------------------------- |
| INVALID_OTP         | Incorrect OTP              |
| OTP_EXPIRED         | OTP expired                |
| OTP_MAX_ATTEMPTS    | Too many attempts          |
| MAGIC_LINK_EXPIRED  | Magic link expired         |
| TOKEN_INVALID       | Token malformed or unknown |
| USER_NOT_FOUND      | Email/phone not registered |
| RATE_LIMIT_EXCEEDED | Abuse protection triggered |
| WEBAUTHN_INVALID    | FIDO2 validation failed    |

---

# 11. Summary

This API spec covers all passwordless flows with:

* Versioned endpoints (`/auth/v1`)
* Hybrid token model
* Magic Link + OTP + WebAuthn + Device Flow
* Session refresh & logout
* Structured error codes
* Enterprise-level patterns

---
