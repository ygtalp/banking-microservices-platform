# Banking Microservices Platform

> A reference implementation of a distributed banking system — 12 Spring Boot microservices covering core banking, payments (SEPA/SWIFT), compliance (AML/KYC), and full observability.

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![License](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![CI](https://github.com/ygtalp/banking-microservices-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/ygtalp/banking-microservices-platform/actions/workflows/ci.yml)

---

## Overview

A distributed banking platform demonstrating enterprise architecture patterns: SAGA orchestration for distributed transactions, event-driven communication over Kafka, multi-currency support, real-time fraud detection, and regulatory compliance (AML/KYC/SEPA).

The focus of this project is the hard parts of payments and core-banking systems — service isolation, distributed-transaction consistency, idempotency under partial failure, and production-grade observability — rather than feature breadth.

> **On how this was built:** scaffolding and boilerplate were produced with AI-assisted tooling (Claude Code); the service decomposition, architecture, domain modeling, and design trade-offs were driven and reviewed by me. The reasoning behind the key decisions is documented as Architecture Decision Records in [`docs/`](docs/).

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────────────┐
│                       API Gateway (8080)                                  │
│                   Single Entry + Load Balancing                           │
└────────────────────────────┬─────────────────────────────────────────────┘
                             │
                             ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                       Eureka Server (8761)                                  │
│                       Service Discovery                                     │
└─┬─────┬─────┬─────┬─────┬─────┬─────┬──────┬──────┬──────┬──────┬────────┘
  │     │     │     │     │     │     │      │      │      │      │
  ▼     ▼     ▼     ▼     ▼     ▼     ▼      ▼      ▼      ▼      ▼
┌──────────────────────────────────────────────────────────────────────────┐
│ CORE BANKING SERVICES                                                     │
├──────────┬──────────┬──────────┬──────────┬──────────┬──────────┬────────┤
│Account   │Transfer  │Customer  │Auth      │Notify    │Transaction│        │
│(8081)    │(8082)    │(8083)    │(8084)    │(8085)    │(8086)     │        │
│          │          │          │          │          │           │        │
│PostgreSQL│PostgreSQL│PostgreSQL│PostgreSQL│PostgreSQL│PostgreSQL │        │
│Redis     │SAGA      │KYC       │JWT+MFA   │Kafka     │Events     │        │
│Events    │Circuit   │Events    │RBAC      │Redis     │Redis      │        │
│          │Breaker   │Feign     │Events    │Templates │Audit      │        │
└──────────┴──────────┴──────────┴──────────┴──────────┴──────────┴────────┘

┌──────────────────────────────────────────────────────────────────────────┐
│ COMPLIANCE & RISK SERVICES                                                │
├──────────┬──────────┬──────────┐                                          │
│Fraud     │AML       │SEPA      │                                          │
│(8087)    │(8093)    │(8092)    │                                          │
│          │          │          │                                          │
│Rules     │Sanctions │ISO 20022 │                                          │
│Risk Score│Screening │IBAN      │                                          │
│Events    │Cases     │BIC       │                                          │
│Redis     │Reporting │Batches   │                                          │
└──────────┴──────────┴──────────┘                                          │

┌──────────────────────────────────────────────────────────────────────────┐
│ PRODUCT SERVICES                                                          │
├──────────┬──────────┬──────────┐                                          │
│Loan      │Card      │Statement │                                          │
│(8088)    │(8089)    │(8091)    │                                          │
└──────────┴──────────┴──────────┘                                          │

┌──────────────────────────────────────────────────────────────────────────┐
│ OBSERVABILITY STACK                                                       │
├─────────────────┬─────────────────┬─────────────────┬───────────────────┤
│ Zipkin (9411)   │ Prometheus (9090)│ Grafana (3000)  │ ELK Stack         │
│ Distributed     │ Metrics          │ Dashboards      │ Centralized Logs  │
│ Tracing         │ Collection       │ Visualization   │ Search & Analytics│
└─────────────────┴─────────────────┴─────────────────┴───────────────────┘

┌──────────────────────────────────────────────────────────────────────────┐
│ DATA & MESSAGING LAYER                                                    │
├─────────────────┬─────────────────┬─────────────────┐                    │
│ PostgreSQL (5432)│ Redis (6379)    │ Kafka (9092)    │                    │
│ Database/service │ Cache + Sessions│ Event Streaming │                    │
│ Liquibase        │ Idempotency     │ Zookeeper (2181)│                    │
└─────────────────┴─────────────────┴─────────────────┘                    │
```

---

## Services

| Service | Port | Purpose | Key Features |
| --- | --- | --- | --- |
| **Account** | 8081 | Account lifecycle | IBAN generation (MOD-97), multi-currency, Redis cache, events |
| **Transfer** | 8082 | Money transfers | SAGA orchestration, idempotency, circuit breaker |
| **Customer** | 8083 | Customer management | KYC workflow, document verification, events |
| **Auth** | 8084 | AuthN / AuthZ | JWT, MFA (OTP/TOTP), RBAC, token blacklisting |
| **Notification** | 8085 | Notifications | Email, SMS, push, in-app, templates |
| **Transaction** | 8086 | Transaction history | Event-driven recording, audit trail |
| **Fraud Detection** | 8087 | Real-time fraud checks | Rule engine, risk scoring, manual review |
| **Loan** | 8088 | Loan management | Lifecycle, applications, approvals |
| **Card** | 8089 | Card management | Issuance, activation, blocking |
| **Statement** | 8091 | Statement generation | PDF generation, reports, caching |
| **SEPA** | 8092 | SEPA payments | ISO 20022, IBAN/BIC validation, batches, R-transactions |
| **AML** | 8093 | Anti-Money-Laundering | Sanctions screening (OFAC/EU/UN), risk scoring, reporting |

Each service owns its database (database-per-service) and communicates asynchronously over Kafka, with synchronous calls via OpenFeign where needed.

---

## Tech Stack

**Core:** Java 17 LTS · Spring Boot 3.2 · Maven
**Data:** PostgreSQL 15 (database per service) · JPA/Hibernate · Liquibase · Redis 7.2
**Messaging:** Apache Kafka 3.6 · Zookeeper
**Microservices:** Spring Cloud Eureka · Spring Cloud Gateway · OpenFeign · Resilience4j (circuit breaker, retry, rate limiter)
**Security:** JWT · RBAC · BCrypt · TOTP/OTP MFA · Redis token blacklisting
**Observability:** Zipkin · Micrometer + Prometheus · ELK · Grafana
**API docs:** OpenAPI 3.0 / Swagger UI (springdoc)
**DevOps:** Docker · Docker Compose · Spring Boot Actuator

---

## Key Features

**Architecture patterns**
- SAGA pattern — distributed transactions with compensation
- Event-driven architecture — Kafka-based asynchronous communication
- Circuit breaker (Resilience4j) for fault tolerance
- Redis-based idempotency for duplicate prevention
- Database-per-service isolation

**Banking domain**
- IBAN generation with MOD-97 checksum validation
- Multi-currency (TRY, USD, EUR, GBP)
- SEPA: ISO 20022 XML, IBAN/BIC validation, R-transactions
- AML/CFT: sanctions screening (OFAC, EU, UN), risk scoring
- KYC verification workflow
- Real-time fraud detection with a rule engine

**Financial accuracy**
- `BigDecimal` for monetary values (precision 19, scale 2)
- Pessimistic locking for concurrent transaction safety
- Immutable audit trail via event sourcing

**Security**
- JWT (HS512) with short-lived access + refresh tokens
- MFA (TOTP + email/SMS OTP)
- RBAC with default roles
- Account lock-out after repeated failed attempts

---

## Getting Started

### Prerequisites
- Java 17 (LTS), Maven 3.9+, Docker Desktop, Git

### Run
```bash
git clone https://github.com/ygtalp/banking-microservices-platform.git
cd banking-microservices-platform

mvn clean package -DskipTests
docker-compose up -d
```

### Verify
```bash
curl http://localhost:8761                       # Eureka — services registered
curl http://localhost:8080/actuator/health       # API gateway health
```

### Dashboards
- Eureka: `http://localhost:8761`
- API Gateway: `http://localhost:8080`
- Zipkin: `http://localhost:9411`
- Prometheus: `http://localhost:9090`
- Grafana: `http://localhost:3000` (admin/admin)
- Kibana: `http://localhost:5601`

---

## Testing

```bash
mvn test                                # unit tests
mvn verify                              # unit + integration
mvn clean verify jacoco:report          # with coverage report
```

Coverage reports are generated at `{service}/target/site/jacoco/index.html`.

---

## Documentation

- [Architecture Decision Records](docs/) — the reasoning behind key design choices (service boundaries, SAGA vs. 2PC, idempotency strategy, etc.)
- Per-service documentation lives in [`docs/`](docs/): domain model, API reference, event schemas, and configuration.

---

## Status

Implemented: core banking (account, transfer, customer), security (JWT/MFA/RBAC), observability stack, transaction/notification/fraud services, lending and cards, and compliance (AML, SEPA).

Possible future directions: schema-per-tenant multi-tenancy, SWIFT/FX rails, and a Kubernetes deployment (Helm).

---

## License

MIT — see [LICENSE](LICENSE).

---

## Author

**Yiğit Alp Ünal**
- GitHub: [@ygtalp](https://github.com/ygtalp)
- LinkedIn: [linkedin.com/in/yigitaunal](https://linkedin.com/in/yigitaunal)
- Website: [yigitalpunal.com](https://yigitalpunal.com)
