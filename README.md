# Multi-Tenant SaaS Platform

A production-grade multi-tenant SaaS backend built with Java Spring Boot 3, demonstrating
enterprise patterns used at product companies like Razorpay, Zepto, and Grow.

## Architecture

Client → Spring Security (JWT Filter) → Controllers → Services
↓
PostgreSQL (tenant-isolated)
Redis (tenant config cache)
Kafka (async audit events)

## Key Features

- Multi-tenancy — Schema-level tenant isolation with tenant_id on every query
- JWT Auth — Stateless auth with 15-min access tokens + 7-day refresh token rotation
- RBAC — SUPER_ADMIN / ADMIN / MEMBER role hierarchy with @PreAuthorize method security
- Plan enforcement — FREE (3 users), BASIC (10), PRO (50), ENTERPRISE (unlimited)
- Redis caching — Tenant config cached with 10-min TTL, evicted on plan upgrades
- Kafka audit trail — Every user action published as event, consumed and persisted asynchronously
- Integration tests — 8 tests covering auth, RBAC, plan limits, and tenant isolation

## Tech Stack

| Layer | Technology |
| Framework | Spring Boot 3.3, Java 21 |
| Security | Spring Security 6, JWT (JJWT 0.12) |
| Database | PostgreSQL 16, Spring Data JPA, Flyway |
| Cache | Redis 7 (Lettuce client) |
| Messaging | Apache Kafka 3.7 |
| Testing | JUnit 5, MockMvc |
| Infrastructure | Docker Compose |

## API Endpoints

### Auth

POST /api/auth/register   — Register new tenant + super admin
POST /api/auth/login      — Login (tenant-scoped)
POST /api/auth/refresh    — Refresh access token
GET  /api/auth/me         — Get current user profile

### Users (requires auth)

GET  /api/users           — List users in my tenant
POST /api/users/invite    — Invite user (ADMIN+ only)
PATCH /api/users/{id}/deactivate — Deactivate user (ADMIN+ only)


### Tenants (requires auth)

GET   /api/tenants/me     — Get my tenant info (Redis cached)
PATCH /api/tenants/plan   — Upgrade plan (SUPER_ADMIN only)


### Audit

GET /api/audit            — View audit logs (ADMIN+ only)


## Running Locally

### Prerequisites
- Java 21
- Docker Desktop

### Start infrastructure
docker-compose up -d

### Run the app
./mvnw spring-boot:run

### Run tests
./mvnw test

## Design Decisions

ThreadLocal for tenant context — Each request thread carries tenantId in TenantContext
(ThreadLocal), ensuring complete isolation without passing it through every method call.

JWT encodes tenantId — Every token carries tenantId and role as claims, making
every request fully self-contained without a DB lookup for authorization.

Kafka for audit events — Audit logging is fire-and-forget via Kafka, keeping the
main request path fast. The consumer persists events asynchronously.

Redis cache eviction on plan upgrade — When a tenant upgrades their plan, the cache
is explicitly evicted so the next request picks up fresh limits from the DB.