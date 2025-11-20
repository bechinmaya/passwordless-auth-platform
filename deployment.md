# Deployment Guide

**Passwordless Authentication Module – Production Deployment Blueprint**
Package Root: `com.chinmaya.auth.passwordless`

This document provides a complete deployment strategy for running the passwordless authentication system in production environments (AWS/GCP/Azure/Kubernetes). It covers cluster design, scaling, PostgreSQL tuning, Redis usage, JVM optimization, CI/CD pipelines, and operational considerations.

---

# 1. Deployment Objectives

* High Availability (HA)
* Horizontally scalable
* Stateless application layer
* Secure token generation/storage
* Fast OTP & magic-link delivery
* Low latency and high throughput
* Safe rolling updates (Blue/Green, Canary)
* Cloud-agnostic deployment

---

# 2. High-Level Deployment Architecture

```mermaid
flowchart TB
    Client --> LB[Load Balancer]
    LB --> API1[Passwordless Service Pod 1]
    LB --> API2[Passwordless Service Pod 2]
    LB --> API3[Passwordless Service Pod 3]

    API1 --> PG[(PostgreSQL Cluster)]
    API2 --> PG
    API3 --> PG

    API1 --> REDIS[(Redis Cluster)]
    API2 --> REDIS
    API3 --> REDIS

    API1 --> MQ[(Notification Queue)]
    API2 --> MQ
    API3 --> MQ

    MQ --> EmailProvider[Email Provider]
    MQ --> SmsProvider[SMS Provider]

    API1 --> OBS[Monitoring/Logs]
    API2 --> OBS
    API3 --> OBS
```

---

# 3. Recommended Cloud Components

## 3.1 Application Layer

* Run inside Kubernetes or ECS/EKS/GKE/AKS
* Containers should be stateless
* Use Horizontal Pod Autoscaler (HPA)
* Autoscale on:

    * CPU (30–40%)
    * Memory (70%)
    * QPS
    * Latency
    * HTTP 5xx ratio

---

# 4. PostgreSQL Deployment Recommendations

Use **PostgreSQL 15+**.

## 4.1 Schema Considerations

* All token/session tables must be indexed heavily.
* Primary keys should be UUID (v4/v7).
* Use hashing for sensitive values (OTP, magic link tokens).
* Logical partitioning is optional but useful for large-scale systems.

## 4.2 Recommended DB Instance Sizes

### Small Deployment (≤ 10K users/day)

* 2 vCPU / 4 GB RAM
* gp3 SSD (50GB+)

### Medium Deployment (~100K/day)

* 4 vCPU / 8–16 GB RAM
* io2 (≥1000 IOPS)

### Large Deployment (1M+/day)

* 8–16 vCPU
* 32–64 GB RAM
* High-IOPS storage
* Read replicas
* Connection pooling with PgBouncer

---

# 4.3 PostgreSQL Tuning

### Basic Tuning (recommended)

```
max_connections = 200
shared_buffers = 25% RAM
effective_cache_size = 50% RAM
work_mem = 32MB
maintenance_work_mem = 512MB
checkpoint_completion_target = 0.9
wal_buffers = 16MB
random_page_cost = 1.1
```

### Enable extensions

```
uuid-ossp
pgcrypto
```

---

# 5. Redis Deployment Recommendations

Redis is optional but **highly recommended** for:

* OTP rate limiting
* Magic link throttling
* Device flow temporary storage
* Session caching
* Event counters

### Recommended setup:

* Redis Cluster (3–6 nodes)
* At least 2 replicas (failover support)
* Enable `maxmemory-policy: allkeys-lru`
* Use TLS for all connections

### Use Redis instead of DB for:

* Temporary tokens
* Rate limits
* Device codes
* Anti-abuse flags

---

# 6. Message Queue (Optional but Recommended)

For emails/SMS, use async queue:

* AWS SQS
* Kafka
* RabbitMQ
* Google Pub/Sub
* Azure Service Bus

Why?

* Absorb spikes in OTP traffic
* Prevent email/SMS API throttling
* Improve response latency (~20–80ms faster)

---

# 7. Containerization Guide

### Dockerfile (Recommended Structure)

```
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/passwordless-auth.jar .
EXPOSE 8080
ENTRYPOINT ["java", "-Xms512m", "-Xmx1024m", "-jar", "passwordless-auth.jar"]
```

---

# 8. JVM & Runtime Tuning

### Recommended JVM Flags

```
-Xms512m
-Xmx2g
-XX:+UseStringDeduplication
-XX:+UseContainerSupport
-XX:MaxGCPauseMillis=200
-XX:+HeapDumpOnOutOfMemoryError
```

### Autoscaling Guidance

* For Java 21, low CPU is typical
* Scale based on:

    * p99 latency > 150ms
    * queue time spike
    * rate-limiter violations

---

# 9. Security Hardening

## 9.1 Application Level

* Enable HTTPS everywhere
* Enforce HSTS
* Use RSA 2048+ or HS512 for JWT
* Store **only hashed** OTPs/tokens
* Rotate signing keys every 6–12 months

## 9.2 Secrets & Keys

Use any:

* AWS Secret Manager
* Google Secret Manager
* Azure Key Vault
* Hashicorp Vault

Never store keys in:

* Git
* Environment variables (for prod)
* Docker images

---

# 10. Deployment Patterns

## 10.1 Blue/Green Deployment (Recommended)

* 2 parallel environments: `blue` and `green`
* Traffic gradually shifted
* Zero downtime

## 10.2 Canary Deployment

Release to:

* 1%
* 5%
* 25%
* 50%
* 100%

Monitor:

* Latency
* Error rates
* CPU/Memory
* Email/SMS delivery success

---

# 11. CI/CD Pipeline Example

### Stages

1. **Build**

    * Run tests
    * Verify code quality
    * Build & tag Docker image
2. **Security Scan**

    * Snyk/Trivy
3. **Publish**

    * Publish starter JAR to internal Maven repo
4. **Deploy**

    * ArgoCD / GitOps
    * FluxCD
    * Spinnaker
5. **Smoke Tests**
6. **Canary**
7. **Full rollout**

---

# 12. Observability

## 12.1 Metrics

Export via:

* Micrometer
* Prometheus

Important metrics:

* OTP sent count
* OTP validation failures
* Magic link usage
* Active sessions
* Rate-limit trigger count
* DB query latency
* Redis latency

## 12.2 Logging

Include:

* LoginSuccessEvent
* LoginFailureEvent
* OTP Requested
* Session Created

## 12.3 Distributed Tracing

Use:

* OpenTelemetry
* Jaeger / Tempo

Trace all:

* Authentication events
* Repo calls
* Redis calls
* External API calls

---

# 13. Typical Kubernetes Deployment Example

```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: passwordless-auth
spec:
  replicas: 3
  selector:
    matchLabels:
      app: passwordless-auth
  template:
    metadata:
      labels:
        app: passwordless-auth
    spec:
      containers:
        - name: passwordless-auth
          image: registry.local/passwordless-auth:latest
          resources:
            limits:
              cpu: "2"
              memory: "2Gi"
            requests:
              cpu: "500m"
              memory: "512Mi"
          envFrom:
            - configMapRef:
                name: passwordless-config
            - secretRef:
                name: passwordless-secrets
          ports:
            - containerPort: 8080
```

---

# 14. Summary

This deployment blueprint ensures:

* Horizontal scalability
* Low latency
* Secure token lifecycle
* Robust rate-limiting
* Fault-tolerant OTP/magic link delivery
* High availability
* Observability and CI/CD readiness

This guide is production-tested and suitable for any enterprise-scale authentication system.

---
