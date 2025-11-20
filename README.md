# Passwordless Authentication Module
**Java • Spring Boot • PostgreSQL • Starter JAR • SOLID • Clean Architecture**

A production-grade, enterprise-ready **passwordless authentication system** built for modern Spring Boot applications.  
Designed as a **plug-and-play starter JAR**, it enables multiple forms of secure sign-in without passwords:

- Magic Link Authentication
- Email OTP
- SMS OTP
- WebAuthn (FIDO2)
- Device Flow (QR-based login linking)
- Extensible provider model

Built with **clean architecture**, following **SOLID principles**, and fully modularized for maximum flexibility.

---

## ✨ Features

### ✔ Passwordless First
- No password storage
- Time-bound secure tokens
- Anti-bruteforce protections

### ✔ Multiple Sign-in Methods
| Method | Description |
|--------|-------------|
| Magic Link | One-click sign-in via email link |
| Email OTP | Numeric OTP sent via email |
| SMS OTP | OTP sent via SMS provider |
| WebAuthn | FIDO2 hardware-key or biometrics |
| Device Flow | QR-based login for seamless desktop ↔ mobile |  

### ✔ Pluggable & Extensible
- Multiple providers (Email/SMS)
- Override with your own implementations
- Extension points for custom flows

### ✔ Spring Boot Starter Auto-Configuration
- Works out-of-the-box with ZERO configuration
- Just add dependency → expose `/auth/*` endpoints

### ✔ PostgreSQL Optimized
- Tables prefixed with `auth_`
- Ready for partitioning
- Highly indexed for large-scale traffic

### ✔ Enterprise Security
- Token hashing
- Replay protection
- Rate limiting
- Audit logging

---

## 🚀 Quick Start

### 1. Add Dependency

```xml
<dependency>
    <groupId>com.chinmaya.auth</groupId>
    <artifactId>passwordless-auth-starter</artifactId>
    <version>1.0.0</version>
</dependency>
