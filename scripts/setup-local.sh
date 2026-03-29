#!/usr/bin/env bash
# scripts/setup-local.sh
# One-command local setup: builds images and starts the full stack.
# Usage: ./scripts/setup-local.sh [compose|kind]

set -euo pipefail

MODE=${1:-compose}   # 'compose' (default) or 'kind'
GREEN='\033[0;32m'
BLUE='\033[0;34m'
NC='\033[0m'

log()  { echo -e "${BLUE}▶ $1${NC}"; }
done() { echo -e "${GREEN}✓ $1${NC}"; }

check_deps() {
    log "Checking dependencies..."
    for cmd in docker java mvn; do
        command -v "$cmd" >/dev/null 2>&1 || { echo "❌ '$cmd' not found. Please install it."; exit 1; }
    done

    if [[ "$MODE" == "kind" ]]; then
        for cmd in kind kubectl helm terraform; do
            command -v "$cmd" >/dev/null 2>&1 || { echo "❌ '$cmd' not found."; exit 1; }
        done
    fi
    done "All dependencies present"
}

setup_compose() {
    log "Setting up with Docker Compose..."

    cp .env.example .env
    log "Building Docker images (multi-stage — first build takes ~3 min)..."
    docker compose build --no-cache

    log "Starting all services..."
    docker compose up -d

    log "Waiting for services to become healthy..."
    sleep 10

    echo ""
    echo -e "${GREEN}════════════════════════════════════════${NC}"
    echo -e "${GREEN}  BlogForge is running! 🚀${NC}"
    echo -e "${GREEN}════════════════════════════════════════${NC}"
    echo ""
    echo "  user-service  → http://localhost:8080/api/v1/users"
    echo "  post-service  → http://localhost:8081/api/v1/posts"
    echo "  Swagger UI    → http://localhost:8080/swagger-ui.html"
    echo "  pgAdmin       → http://localhost:5050  (dev@blogforge.local / admin)"
    echo ""
    echo "  Stop:  docker compose down"
    echo "  Logs:  docker compose logs -f user-service"
    echo ""
}

setup_kind() {
    log "Setting up with Kind + Terraform + Helm..."

    log "Building Docker images..."
    DOCKER_BUILDKIT=1 docker build --target runtime \
        -t blogforge/user-service:1.0.0 \
        -f user-service/Dockerfile .
    DOCKER_BUILDKIT=1 docker build --target runtime \
        -t blogforge/post-service:1.0.0 \
        -f post-service/Dockerfile .
    done "Images built"

    log "Applying Terraform (creates Kind cluster + deploys Helm chart)..."
    cd terraform
    terraform init -input=false
    terraform apply -auto-approve -var="app_version=1.0.0"
    export KUBECONFIG=$(terraform output -raw kubeconfig_path)
    cd ..
    done "Terraform applied"

    log "Waiting for pods to be ready..."
    kubectl wait --for=condition=ready pod \
        -l app=user-service -n blogforge --timeout=120s
    kubectl wait --for=condition=ready pod \
        -l app=post-service -n blogforge --timeout=120s

    echo ""
    echo -e "${GREEN}════════════════════════════════════════════════${NC}"
    echo -e "${GREEN}  BlogForge is running on Kind! 🚀${NC}"
    echo -e "${GREEN}════════════════════════════════════════════════${NC}"
    echo ""
    echo "  Add to /etc/hosts:  127.0.0.1  blogforge.local"
    echo ""
    echo "  user-service  → http://blogforge.local:8888/api/v1/users"
    echo "  post-service  → http://blogforge.local:8888/api/v1/posts"
    echo ""
    echo "  Or port-forward directly:"
    echo "  kubectl port-forward svc/user-service-svc 8080:8080 -n blogforge"
    echo "  kubectl port-forward svc/post-service-svc 8081:8081 -n blogforge"
    echo ""
    echo "  KUBECONFIG=$(terraform -chdir=terraform output -raw kubeconfig_path)"
    echo ""
    echo "  Tear down:  cd terraform && terraform destroy -auto-approve"
    echo ""
}

check_deps

case "$MODE" in
    compose) setup_compose ;;
    kind)    setup_kind    ;;
    *)
        echo "Usage: $0 [compose|kind]"
        echo "  compose — Docker Compose (recommended for quick start)"
        echo "  kind    — Kind cluster via Terraform + Helm"
        exit 1
        ;;
esac
