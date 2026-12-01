<#
.SYNOPSIS
    Automated deployment script for Bulk Basket on Minikube.

.DESCRIPTION
    1. Checks if Minikube is running (starts it if needed).
    2. Loads locally built Docker images into Minikube (avoiding re-builds).
    3. Applies Kubernetes manifests in staged dependency order with readiness waits.
    4. Displays pod/service status and accessible Minikube service URLs.

.PARAMETER SkipImageLoad
    Skip loading local Docker images into Minikube if already loaded.

.PARAMETER BuildImages
    Force build images via docker-compose before loading into Minikube.

.PARAMETER TimeoutSeconds
    Timeout in seconds to wait for each service readiness (default: 180s).
#>

[CmdletBinding()]
param (
    [switch]$SkipImageLoad,
    [switch]$BuildImages,
    [int]$TimeoutSeconds = 180
)

$ErrorActionPreference = "Stop"

function Write-Step {
    param([string]$Message)
    Write-Host "`n=================================================================" -ForegroundColor Cyan
    Write-Host " $Message" -ForegroundColor Cyan
    Write-Host "=================================================================" -ForegroundColor Cyan
}

function Write-Success {
    param([string]$Message)
    Write-Host " [SUCCESS] $Message" -ForegroundColor Green
}

function Write-Info {
    param([string]$Message)
    Write-Host " [INFO] $Message" -ForegroundColor Yellow
}

function Write-Err {
    param([string]$Message)
    Write-Host " [ERROR] $Message" -ForegroundColor Red
}

# --- 1. Check Prerequisites ---
Write-Step "1. Checking Prerequisites"

if (-not (Get-Command "kubectl" -ErrorAction SilentlyContinue)) {
    Write-Err "kubectl is not installed or not in PATH. Please install kubectl."
    exit 1
}
Write-Success "kubectl found."

if (-not (Get-Command "minikube" -ErrorAction SilentlyContinue)) {
    Write-Err "minikube is not installed or not in PATH. Please install minikube."
    exit 1
}
Write-Success "minikube found."

# --- 2. Check/Start Minikube ---
Write-Step "2. Ensuring Minikube is Running"

$minikubeStatus = & minikube status --format "{{.Host}}" 2>$null
if ($minikubeStatus -ne "Running") {
    Write-Info "Minikube is not running. Starting minikube (driver: docker, memory: 4096MB, cpus: 2)..."
    & minikube start --driver=docker --memory=4096 --cpus=2
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Failed to start Minikube. Please check Docker and Minikube logs."
        exit 1
    }
    Write-Success "Minikube started successfully."
} else {
    Write-Success "Minikube is already running."
}

# --- 3. Manage & Load Local Docker Images ---
Write-Step "3. Loading Local Images into Minikube"

$appImages = @(
    "bulk_basket-discovery-service:latest",
    "bulk_basket-api-gateway:latest",
    "bulk_basket-identity-service:latest",
    "bulk_basket-order-service:latest",
    "bulk_basket-negotiation-service:latest",
    "bulk_basket-fulfillment-payment-service:latest",
    "bulk_basket-frontend:latest"
)

if ($BuildImages) {
    Write-Info "Building all service images via docker-compose..."
    & docker-compose build
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Failed to build Docker images."
        exit 1
    }
}

if (-not $SkipImageLoad) {
    foreach ($img in $appImages) {
        Write-Info "Loading $img into Minikube cache..."
        & minikube image load $img
        if ($LASTEXITCODE -ne 0) {
            Write-Err "Failed to load $img into Minikube. Make sure the image exists locally ('docker images')."
            exit 1
        }
    }
    Write-Success "All local images successfully loaded into Minikube."
} else {
    Write-Info "Skipping image loading as requested (-SkipImageLoad)."
}

# --- 4. Apply Kubernetes Manifests in Order ---
Write-Step "4. Deploying Kubernetes Manifests"

# Stage 1: Namespace, ConfigMap, and Secrets
Write-Info "Applying k8s/00-namespace-config.yaml (Namespace, ConfigMap, Secrets)..."
& kubectl apply -f k8s/00-namespace-config.yaml
if ($LASTEXITCODE -ne 0) { exit 1 }

# Stage 2: Infrastructure (PostgreSQL, Redis, Kafka)
Write-Info "Applying k8s/01-infrastructure.yaml (PostgreSQL, Redis, Kafka)..."
& kubectl apply -f k8s/01-infrastructure.yaml
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Info "Waiting for PostgreSQL to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=postgres --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for Redis to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=redis --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for Kafka to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=kafka --timeout="${TimeoutSeconds}s"
Write-Success "Infrastructure pods are Ready."

# Stage 3: Platform Services (Discovery Service, API Gateway)
Write-Info "Applying k8s/02-platform-services.yaml (Discovery Service, API Gateway)..."
& kubectl apply -f k8s/02-platform-services.yaml
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Info "Waiting for Discovery Service (Eureka) to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=discovery-service --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for API Gateway to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=api-gateway --timeout="${TimeoutSeconds}s"
Write-Success "Platform services are Ready."

# Stage 4: Domain Microservices (Identity, Order, Negotiation, Fulfillment)
Write-Info "Applying k8s/03-microservices.yaml (Identity, Order, Negotiation, Fulfillment)..."
& kubectl apply -f k8s/03-microservices.yaml
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Info "Waiting for Identity Service to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=identity-service --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for Order Service to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=order-service --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for Negotiation Service to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=negotiation-service --timeout="${TimeoutSeconds}s"

Write-Info "Waiting for Fulfillment & Payment Service to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=fulfillment-payment-service --timeout="${TimeoutSeconds}s"
Write-Success "All microservices are Ready."

# Stage 5: Frontend
Write-Info "Applying k8s/04-frontend.yaml (React SPA)..."
& kubectl apply -f k8s/04-frontend.yaml
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Info "Waiting for Frontend to be Ready..."
& kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=app=frontend --timeout="${TimeoutSeconds}s"
Write-Success "Frontend is Ready."

# --- 5. Summary and Access URLs ---
Write-Step "5. Deployment Complete - Cluster Status"

Write-Host "`nPods in 'bulk-basket' namespace:" -ForegroundColor Cyan
& kubectl get pods -n bulk-basket -o wide

Write-Host "`nServices in 'bulk-basket' namespace:" -ForegroundColor Cyan
& kubectl get svc -n bulk-basket

Write-Step "6. Application Access URLs"

$frontendUrl = (& minikube service frontend -n bulk-basket --url 2>$null) | Select-Object -First 1
$gatewayUrl  = (& minikube service api-gateway -n bulk-basket --url 2>$null) | Select-Object -First 1
$eurekaUrl   = (& minikube service discovery-service -n bulk-basket --url 2>$null) | Select-Object -First 1

Write-Host "Web Application:    $frontendUrl" -ForegroundColor Green
Write-Host "API Gateway:        $gatewayUrl" -ForegroundColor Green
Write-Host "Eureka Dashboard:   $eurekaUrl" -ForegroundColor Green
Write-Host "`nTo open the frontend in your default browser, run:" -ForegroundColor Yellow
Write-Host "  minikube service frontend -n bulk-basket" -ForegroundColor White
Write-Host "=================================================================" -ForegroundColor Cyan
