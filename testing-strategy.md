# Testing Strategy

**Passwordless Authentication Module – Complete Test Plan**
Package Root: `com.chinmaya.auth.passwordless`

This document outlines a comprehensive testing strategy including unit testing, integration testing with Testcontainers, API contract tests, load testing, security testing, chaos testing, and CI integration.

---

# 1. Testing Objectives

* Ensure correctness across all authentication flows
* Validate SOLID & Clean Architecture boundaries
* Catch regressions via CI
* Achieve high coverage for core logic
* Simulate production-like environments
* Test for security vulnerabilities
* Validate performance under load

---

# 2. Test Pyramid for This Module

```mermaid
triangle
    UP["E2E Tests (5%)"]
    MID["Integration Tests (25%)"]
    BASE["Unit Tests (70%)"]
```

Most tests should be **unit tests**, with targeted integration tests using **Testcontainers**.

---

# 3. Unit Tests

Target module:
`core`, `providers`, `api` (controller logic via MockMVC)

## 3.1 What to Unit Test

### MagicLinkService

* createMagicLink → token saved, email triggered
* verifyMagicLink → token validated, user session created

### OtpService

* OTP generation (6-digit, expiry, hashing)
* OTP validation (hash match, attempts, expiry)

### SessionService

* session creation
* refresh token validation
* logout / logout-all

### RateLimitService

* key generation
* over-limit detection

### TokenSigner / TokenVerifier

* JWT signing
* expiration checks
* invalid signature cases

### Providers (default implementations)

* EmailSender
* SmsSender
* MagicLinkGenerator

---

# 4. Unit Testing Tools

* **JUnit 5**
* **Mockito**
* **AssertJ**
* **Spring Boot Test (for API layer unit tests)**

---

# 5. Example Unit Test Structure

```
passwordless-auth-core/
  src/test/java/
    MagicLinkServiceTest.java
    OtpServiceTest.java
    SessionServiceTest.java
```

---

# 6. Integration Tests (Testcontainers)

Integration tests must use realistic infrastructure:

* **PostgreSQL Testcontainer**
* **Redis Testcontainer**
* **Spring Boot Test** wired to real containers

## 6.1 Example Setup

```java
@SpringBootTest
@Testcontainers
class OtpIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15");

    @Container
    static GenericContainer<?> redis =
        new GenericContainer<>("redis:7").withExposedPorts(6379);

    @Test
    void testEmailOtpFlow() {
        // send OTP
        // verify DB entry
        // verify validation logic
    }
}
```

---

# 7. API Integration Tests (MockMVC)

Use `@WebMvcTest` for controllers:

```java
@WebMvcTest(MagicLinkController.class)
class MagicLinkControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    MagicLinkService service;

    @Test
    void shouldReturn200OnRequest() throws Exception {
        mvc.perform(post("/auth/v1/magic-link/request")
                .content("{\"email\":\"a@b.com\"}")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk());
    }
}
```

---

# 8. Contract Testing (Optional but Recommended)

Use **Spring Cloud Contract** or **Pact** if:

* Multiple teams depend on this module
* Module is deployed independently

Contract tests ensure API compatibility across versions.

---

# 9. Load Testing (Performance)

Use **k6** or **Gatling**.

## 9.1 Scenarios to Test

### OTP Load

* 500–2000 OTP requests/sec
* Rate limit enforcement

### Session Refresh Load

* 2000–5000 refresh/sec

### Magic Link Flow

* Burst patterns
* Link validations

### Database Load

* Index performance
* Token lookup stress tests

---

## 9.2 Example k6 Script

```javascript
import http from "k6/http";

export default function () {
  http.post("https://api.local/auth/v1/otp/email/request", JSON.stringify({
    email: "test@example.com"
  }), {
    headers: { "Content-Type": "application/json" }
  });
}
```

---

# 10. Security Testing

## 10.1 Mandatory tests

* Token tampering (invalid signature)
* Expired tokens
* Token replay attacks
* OTP brute-force (attempt limits)
* Magic link leakage
* SQL injection (repo layer must use parameterized queries)
* Open redirect protection for redirect URLs

---

# 11. Chaos Testing (Resilience)

Use **Chaos Monkey for Spring Boot** or **Litmus Chaos**.

### Scenarios:

* DB down
* Redis latency spike
* Redis crash
* Email provider outage
* Token signing service unavailable

Expected behavior:

* Module should degrade gracefully
* No corrupt session state
* Errors should be actionable

---

# 12. Test Coverage Targets

| Module              | Target |
| ------------------- | ------ |
| Core Services       | 90%+   |
| Providers           | 80%    |
| API Controllers     | 70%    |
| Persistence Mapping | 80%    |
| Starter Auto-Config | 60%    |

---

# 13. CI Integration

### GitHub Actions Example

```yaml
name: Passwordless CI

on: [push, pull_request]

jobs:
  build:
    runs-on: ubuntu-latest
    services:
      postgres:
        image: postgres:15
        ports: ['5432:5432']
        env:
          POSTGRES_PASSWORD: test
    steps:
      - uses: actions/checkout@v3
      - uses: actions/setup-java@v3
        with:
          distribution: temurin
          java-version: 21
      - name: Run Tests
        run: mvn clean verify
```

---

# 14. What NOT to Mock

Critical security logic **must not be mocked**:

❌ TokenSigner
❌ TokenVerifier
❌ RateLimitService
❌ OTP hash storage
❌ Session persistence

These must be tested with real or Testcontainer infrastructure.

---

# 15. Summary

This testing strategy ensures:

* Confidence across all auth flows
* Realistic integration testing
* Strong API contract stability
* Full performance validation
* Security hardening
* Chaos resilience

This plan is suitable for enterprise deployments and ensures the module remains stable, secure, and scalable.

---
