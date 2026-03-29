# terraform/main.tf
# Provisions a local Kind (Kubernetes-in-Docker) cluster
# and deploys BlogForge via Helm — zero cloud cost.

terraform {
  required_version = ">= 1.7.0"

  required_providers {
    kind = {
      source  = "tehcyx/kind"
      version = "~> 0.4"
    }
    helm = {
      source  = "hashicorp/helm"
      version = "~> 2.12"
    }
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.27"
    }
    null = {
      source  = "hashicorp/null"
      version = "~> 3.2"
    }
  }
}

# ─── Variables ────────────────────────────────────────────────────────
variable "cluster_name" {
  description = "Name of the Kind cluster"
  type        = string
  default     = "blogforge"
}

variable "app_version" {
  description = "Docker image tag to deploy"
  type        = string
  default     = "1.0.0"
}

variable "namespace" {
  description = "Kubernetes namespace"
  type        = string
  default     = "blogforge"
}

# ─── Kind Cluster ─────────────────────────────────────────────────────
resource "kind_cluster" "blogforge" {
  name            = var.cluster_name
  wait_for_ready  = true

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    # 1 control-plane + 2 workers — mimics a real multi-node cluster
    node {
      role = "control-plane"
      # Map host ports for Ingress access
      extra_port_mappings {
        container_port = 80
        host_port      = 8888
        protocol       = "TCP"
      }
    }

    node {
      role = "worker"
    }

    node {
      role = "worker"
    }
  }
}

# ─── Providers configured after cluster exists ────────────────────────
provider "kubernetes" {
  host                   = kind_cluster.blogforge.endpoint
  cluster_ca_certificate = kind_cluster.blogforge.cluster_ca_certificate
  client_certificate     = kind_cluster.blogforge.client_certificate
  client_key             = kind_cluster.blogforge.client_key
}

provider "helm" {
  kubernetes {
    host                   = kind_cluster.blogforge.endpoint
    cluster_ca_certificate = kind_cluster.blogforge.cluster_ca_certificate
    client_certificate     = kind_cluster.blogforge.client_certificate
    client_key             = kind_cluster.blogforge.client_key
  }
}

# ─── Namespace ────────────────────────────────────────────────────────
resource "kubernetes_namespace" "blogforge" {
  metadata {
    name = var.namespace
    labels = {
      app        = "blogforge"
      managed-by = "terraform"
    }
  }
  depends_on = [kind_cluster.blogforge]
}

# ─── Load Docker images into Kind nodes ───────────────────────────────
# Kind clusters don't pull from the internet by default —
# we load locally-built images directly into the cluster nodes.
resource "null_resource" "load_images" {
  triggers = {
    app_version = var.app_version
  }

  provisioner "local-exec" {
    command = <<-EOT
      echo "Loading Docker images into Kind cluster..."
      kind load docker-image blogforge/user-service:${var.app_version} \
        --name ${var.cluster_name}
      kind load docker-image blogforge/post-service:${var.app_version} \
        --name ${var.cluster_name}
      echo "Images loaded successfully."
    EOT
  }

  depends_on = [kind_cluster.blogforge]
}

# ─── Install NGINX Ingress Controller ─────────────────────────────────
resource "helm_release" "nginx_ingress" {
  name             = "ingress-nginx"
  repository       = "https://kubernetes.github.io/ingress-nginx"
  chart            = "ingress-nginx"
  version          = "4.9.1"
  namespace        = "ingress-nginx"
  create_namespace = true
  wait             = true
  timeout          = 300

  set {
    name  = "controller.service.type"
    value = "NodePort"
  }

  set {
    name  = "controller.hostPort.enabled"
    value = "true"
  }

  depends_on = [kind_cluster.blogforge]
}

# ─── Deploy BlogForge via Helm ────────────────────────────────────────
resource "helm_release" "blogforge" {
  name      = "blogforge"
  chart     = "${path.module}/../helm/blogforge"
  namespace = var.namespace
  wait      = true
  timeout   = 600      # 10 min — Spring Boot + Flyway migrations need time

  # Override image tags from Terraform variable
  set {
    name  = "userService.image.tag"
    value = var.app_version
  }

  set {
    name  = "postService.image.tag"
    value = var.app_version
  }

  set {
    name  = "global.imagePullPolicy"
    value = "IfNotPresent"    # use locally-loaded images
  }

  depends_on = [
    kubernetes_namespace.blogforge,
    helm_release.nginx_ingress,
    null_resource.load_images,
  ]
}

# ─── Outputs ──────────────────────────────────────────────────────────
output "cluster_name" {
  value = kind_cluster.blogforge.name
}

output "kubeconfig_path" {
  value       = kind_cluster.blogforge.kubeconfig_path
  description = "Path to kubeconfig — export KUBECONFIG=$(terraform output -raw kubeconfig_path)"
}

output "user_service_url" {
  value = "http://localhost:8888/api/v1/users"
}

output "post_service_url" {
  value = "http://localhost:8888/api/v1/posts"
}

output "swagger_user" {
  value = "http://localhost:8888/swagger-ui.html (via port-forward)"
}
