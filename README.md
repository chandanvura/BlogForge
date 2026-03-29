# BlogForge 🚀

> A production-grade blog and content platform built as a **Java multi-module microservices** project — demonstrating the complete modern DevOps stack from source code to running cluster.

[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2-green)](https://spring.io/projects/spring-boot)
[![Docker](https://img.shields.io/badge/Docker-multi--stage-blue)](https://www.docker.com/)
[![Kubernetes](https://img.shields.io/badge/Kubernetes-Kind-blueviolet)](https://kubernetes.io/)
[![Helm](https://img.shields.io/badge/Helm-3-0f1689)](https://helm.sh/)
[![Terraform](https://img.shields.io/badge/Terraform-1.7-7b42bc)](https://www.terraform.io/)
[![Jenkins](https://img.shields.io/badge/Jenkins-Scripted%20Pipeline-red)](https://www.jenkins.io/)

---

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    blogforge.local                       │
│                  NGINX Ingress Controller                │
└──────────────┬──────────────────────┬───────────────────┘
               │ /api/v1/users        │ /api/v1/posts
               ▼                      ▼
   ┌─────────────────────┐  ┌─────────────────────┐
   │    user-service     │  │    post-service      │
   │   Spring Boot 3.2   │  │   Spring Boot 3.2    │
   │      Port 8080      │  │      Port 8081       │
   │   Redis caching     │  │   Redis caching      │
   │   Flyway migrations │  │   Flyway migrations  │
   └──────────┬──────────┘  └──────────┬───────────┘
              │                        │
              └──────────┬─────────────┘
                         │ (shared)
              ┌──────────▼──────────┐    ┌─────────────────┐
              │     PostgreSQL 16   │    │    Redis 7       │
              │   Port 5432         │    │    Port 6379     │
              │   Flyway-managed    │    │    Cache store   │
              └─────────────────────┘    └─────────────────┘
```

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| Language | Java 17 | All services |
| Framework | Spring Boot 3.2 | REST APIs, DI, JPA |
| Build | Maven (multi-module) | Dependency management |
| Database | PostgreSQL 16 | Persistent storage |
| Migrations | Flyway | Schema versioning |
| Cache | Redis 7 | Response caching (`@Cacheable`) |
| Containers | Docker (multi-stage) | Image build + runtime |
| Local dev | Docker Compose | Full stack with one command |
| Orchestration | Kubernetes (Kind) | Production-like local cluster |
| Packaging | Helm 3 | K8s templating + release management |
| Infra as Code | Terraform | Kind cluster + Helm deploy |
| CI/CD | Jenkins Scripted Pipeline | Build → test → deploy automation |
| API Docs | SpringDoc / Swagger UI | Auto-generated from code |

---

## Project Structure

```
blogforge/
├── common/                      # Shared library (ApiResponse, exceptions)
│   └── src/main/java/com/blogforge/common/
│       ├── dto/ApiResponse.java
│       └── exception/
├── user-service/                # User management microservice
│   ├── Dockerfile               # Multi-stage build
│   └── src/main/java/com/blogforge/user/
│       ├── controller/          # REST endpoints
│       ├── service/             # Business logic + Redis caching
│       ├── repository/          # Spring Data JPA
│       ├── model/               # JPA entities
│       ├── dto/                 # Request/Response DTOs
│       └── config/              # Security + Cache config
├── post-service/                # Blog post microservice
│   ├── Dockerfile
│   └── src/main/java/com/blogforge/post/
│       ├── controller/
│       ├── service/             # Slug generation + caching
│       ├── repository/
│       ├── model/
│       └── dto/
├── docker-compose.yml           # Base Compose config
├── docker-compose.override.yml  # Local dev extras (debug ports, pgAdmin)
├── k8s/                         # Raw Kubernetes manifests
│   ├── namespace.yaml
│   ├── configmap.yaml
│   ├── secret.yaml
│   ├── user-service/
│   ├── post-service/
│   ├── postgres/
│   ├── redis/
│   └── ingress.yaml
├── helm/blogforge/              # Helm chart
│   ├── Chart.yaml
│   ├── values.yaml              # Default values
│   ├── values-prod.yaml         # Production overrides
│   └── templates/               # Go-templated K8s manifests
├── terraform/                   # Infrastructure as Code
│   └── main.tf                  # Kind cluster + Nginx Ingress + Helm deploy
├── Jenkinsfile                  # Scripted CI/CD pipeline
└── scripts/
    └── setup-local.sh           # One-command setup
```

---

## Quick Start

### Option A — Docker Compose (fastest, ~3 min)

```bash
git clone https://github.com/YOUR_USERNAME/blogforge.git
cd blogforge
chmod +x scripts/setup-local.sh
./scripts/setup-local.sh compose
```

That's it. Services available at:

| Service | URL |
|---|---|
| user-service API | http://localhost:8080/api/v1/users |
| post-service API | http://localhost:8081/api/v1/posts |
| Swagger UI (users) | http://localhost:8080/swagger-ui.html |
| Swagger UI (posts) | http://localhost:8081/swagger-ui.html |
| pgAdmin | http://localhost:5050 |

### Option B — Kubernetes via Terraform + Helm (~8 min)

**Prerequisites:** Docker, Kind, kubectl, Helm, Terraform

```bash
git clone https://github.com/YOUR_USERNAME/blogforge.git
cd blogforge
./scripts/setup-local.sh kind
```

Then add to `/etc/hosts`:
```
127.0.0.1  blogforge.local
```

APIs available at `http://blogforge.local:8888/api/v1/...`

### Option C — Manual step-by-step

```bash
# 1. Build Docker images
docker compose build

# 2. Start the stack
docker compose up -d

# 3. Check health
curl http://localhost:8080/actuator/health
curl http://localhost:8081/actuator/health

# 4. Create a user
curl -X POST http://localhost:8080/api/v1/users \
  -H "Content-Type: application/json" \
  -d '{"username":"alice","email":"alice@example.com","password":"password123","fullName":"Alice"}'

# 5. Create a post
curl -X POST http://localhost:8081/api/v1/posts \
  -H "Content-Type: application/json" \
  -d '{"title":"My First Post","content":"Hello World!","authorId":1,"status":"PUBLISHED"}'

# 6. Read the post by slug
curl http://localhost:8081/api/v1/posts/slug/my-first-post
```

---

## API Reference

Full Swagger docs auto-generated at runtime. Sample endpoints:

### user-service (`localhost:8080`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/users` | Register a new user |
| `GET` | `/api/v1/users/{id}` | Get user by ID (Redis cached) |
| `GET` | `/api/v1/users/username/{username}` | Get user by username |
| `GET` | `/api/v1/users?page=0&size=20` | Paginated user list |
| `PATCH` | `/api/v1/users/{id}` | Update profile (cache evicts) |
| `DELETE` | `/api/v1/users/{id}` | Delete user |

### post-service (`localhost:8081`)

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/v1/posts` | Create post (auto-generates slug) |
| `GET` | `/api/v1/posts/{id}` | Get post by ID (increments view count) |
| `GET` | `/api/v1/posts/slug/{slug}` | Get post by URL slug |
| `GET` | `/api/v1/posts` | List published posts (paginated) |
| `GET` | `/api/v1/posts/author/{authorId}` | Posts by author |
| `PATCH` | `/api/v1/posts/{id}` | Update post (publish draft etc.) |
| `DELETE` | `/api/v1/posts/{id}` | Delete post |

---

## Key Engineering Decisions

### Multi-Stage Dockerfile (Layer Cache Optimization)
POMs are copied and dependencies downloaded **before** source code. This means a source code change only rebuilds the last two layers — not the full Maven dependency tree. Build time drops from ~4 min to ~40 sec on subsequent builds.

### Redis Caching Strategy
`@Cacheable` on read paths with `@CacheEvict` on writes. Cache TTL is 10 min for users, 5 min for posts. The JVM is configured with `MaxRAMPercentage=75` to respect container memory limits.

### Flyway Schema Migrations
Every schema change is a versioned SQL file in `src/main/resources/db/migration/`. No `ddl-auto=create` in production — Flyway runs on startup and is idempotent.

### Kubernetes Probe Sequence
`startupProbe` gives Spring Boot 5 minutes to start (30 × 10s). Only then do `livenessProbe` and `readinessProbe` activate. This prevents premature restarts during Flyway migrations on slow starts.

### Helm `--atomic` Flag
If any pod fails to reach Ready state during a Helm upgrade, the entire release is automatically rolled back to the previous revision. Zero manual intervention on deploy failure.

### No Cross-Service Foreign Keys
`post.authorId` is a plain `Long` — not a database FK referencing the users table. Services own their own databases. Inter-service data is fetched via HTTP, not joins.

---

## Development Guide

### Remote Debugging (IntelliJ / VS Code)

Debug ports are exposed via `docker-compose.override.yml`:

```
user-service → localhost:5005
post-service → localhost:5006
```

In IntelliJ: Run → Edit Configurations → Remote JVM Debug → port 5005.

### Kubernetes Commands

```bash
# Export kubeconfig after Kind setup
export KUBECONFIG=$(terraform -chdir=terraform output -raw kubeconfig_path)

# Watch all pods
kubectl get pods -n blogforge -w

# Tail logs
kubectl logs -f deployment/user-service -n blogforge

# Shell into pod
kubectl exec -it deployment/user-service -n blogforge -- sh

# Port-forward for direct access
kubectl port-forward svc/user-service-svc 8080:8080 -n blogforge

# Helm release status
helm status blogforge -n blogforge

# Rollback
helm rollback blogforge -n blogforge
```

### Tear Down

```bash
# Docker Compose
docker compose down -v   # -v removes volumes (wipes DB data)

# Kind cluster
cd terraform && terraform destroy -auto-approve
# Or directly: kind delete cluster --name blogforge
```

---

## CI/CD Pipeline (Jenkins)

The `Jenkinsfile` implements a scripted pipeline:

```
Git Push
    │
    ▼
Checkout + compute imageTag (version + git SHA)
    │
    ▼
Build & Test (Maven in Docker — no Maven on agent)
    │
    ▼
Docker Build — user-service & post-service in PARALLEL
    │
    ▼  (main/develop branches only)
Terraform — provision/update Kind cluster
    │
    ▼
Load images → Kind nodes
    │
    ▼
Helm upgrade --atomic --timeout 10m
    │
    ▼
Verify kubectl rollout status
    │
    ▼
Smoke Test (curl /actuator/health)
    │
    ├── SUCCESS → log ✅
    └── FAILURE → helm rollback → log ❌
```

Feature branches (`feature/*`) run only Build & Test — no deploy.

---

## Prerequisites

| Tool | Version | Install |
|---|---|---|
| Java | 17+ | [sdkman.io](https://sdkman.io) |
| Maven | 3.9+ | [maven.apache.org](https://maven.apache.org) |
| Docker | 24+ | [docker.com](https://docker.com) |
| Kind | 0.22+ | `brew install kind` |
| kubectl | 1.29+ | `brew install kubectl` |
| Helm | 3.14+ | `brew install helm` |
| Terraform | 1.7+ | `brew install terraform` |

---

## License

MIT — see [LICENSE](LICENSE)
