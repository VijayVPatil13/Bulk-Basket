<#
.SYNOPSIS
    Automated deployment script for Bulk Basket on Docker Desktop Kubernetes.

.DESCRIPTION
    1. Verifies kubectl, docker, and switches to the 'docker-desktop' Kubernetes context.
    2. Optionally builds local Docker images via 'docker compose build'.
    3. Imports local 'bulk-basket-*' images into Docker Desktop's kind node ('desktop-control-plane') when present.
    4. Applies Kubernetes manifests in staged dependency order with readiness waits.
    5. Displays pod/service status and optionally starts kubectl port-forwarding.

.PARAMETER BuildImages
    Build all service images via 'docker compose build' before deploying.

.PARAMETER SkipImageLoad
    Skip importing local Docker images into the 'desktop-control-plane' container.

.PARAMETER PortForward
    Keep running after deployment to port-forward frontend (5174), api-gateway (8080), and discovery-service (8761).

.PARAMETER TimeoutSeconds
    Timeout in seconds to wait for each pod readiness check (default: 180).
#>

[CmdletBinding()]
param (
    [switch]$BuildImages,
    [switch]$SkipImageLoad,
    [switch]$PortForward,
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

function Invoke-KubectlWait {
    param(
        [string]$Selector,
        [string]$Label,
        [int]$Timeout
    )
    Write-Info "Waiting for $Label to be Ready..."
    & kubectl wait --namespace bulk-basket --for=condition=ready pod --selector=$Selector --timeout="${Timeout}s"
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Timed out or failed waiting for $Label ($Selector)."
        exit 1
    }
}

# --- 1. Check Prerequisites & Context ---
Write-Step "1. Checking Prerequisites & Docker Desktop Kubernetes"

foreach ($cmd in @("kubectl", "docker")) {
    if (-not (Get-Command $cmd -ErrorAction SilentlyContinue)) {
        Write-Err "$cmd is not installed or not in PATH."
        exit 1
    }
    Write-Success "$cmd found."
}

& kubectl config use-context docker-desktop | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Err "Failed to switch to 'docker-desktop' kubectl context. Enable Kubernetes in Docker Desktop Settings first."
    exit 1
}

& kubectl get nodes | Out-Null
if ($LASTEXITCODE -ne 0) {
    Write-Err "Docker Desktop Kubernetes cluster is not reachable. Make sure Docker Desktop and Kubernetes are running."
    exit 1
}
Write-Success "Connected to 'docker-desktop' Kubernetes context."

# --- 2. Build & Verify Local Images ---
Write-Step "2. Preparing Local Docker Images"

$appImages = @(
    "bulk-basket-discovery-service:latest",
    "bulk-basket-api-gateway:latest",
    "bulk-basket-identity-service:latest",
    "bulk-basket-order-service:latest",
    "bulk-basket-negotiation-service:latest",
    "bulk-basket-fulfillment-payment-service:latest",
    "bulk-basket-frontend:latest"
)

if ($BuildImages) {
    Write-Info "Building all service images via 'docker compose build'..."
    & docker compose build
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Failed to build Docker images."
        exit 1
    }
}

foreach ($img in $appImages) {
    & docker image inspect $img 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Local image '$img' not found. Run '.\deploy-docker-desktop.ps1 -BuildImages' or 'docker compose build' first."
        exit 1
    }
}
Write-Success "All 7 local application images verified."

$kindNode = (& docker ps --filter "name=^desktop-control-plane$" --format "{{.Names}}" 2>$null) | Select-Object -First 1
if (-not $SkipImageLoad -and $kindNode -eq "desktop-control-plane") {
    Write-Info "Detected Docker Desktop kind node '$kindNode'. Importing local images into containerd..."
    foreach ($img in $appImages) {
        Write-Info "Loading $img into $kindNode..."
        # Run pipe via cmd.exe so Windows PowerShell 5.1 does not corrupt the binary tar stream
        & cmd /c "docker save $img | docker exec -i $kindNode ctr -n k8s.io images import -" | Out-Null
        if ($LASTEXITCODE -ne 0) {
            Write-Err "Failed to import '$img' into $kindNode."
            exit 1
        }
    }
    Write-Success "All images imported into $kindNode."
} elseif ($SkipImageLoad) {
    Write-Info "Skipping image import as requested (-SkipImageLoad)."
} else {
    Write-Info "No 'desktop-control-plane' kind container detected; using host Docker daemon image store directly."
}

# --- 3. Apply Kubernetes Manifests in Staged Order ---
Write-Step "3. Deploying Kubernetes Manifests"

$stages = @(
    @{
        Name     = "Namespace, ConfigMap, and Secrets"
        Manifest = "k8s/00-namespace-config.yaml"
        Waits    = @()
    },
    @{
        Name     = "Infrastructure (PostgreSQL, Redis, Kafka)"
        Manifest = "k8s/01-infrastructure.yaml"
        Waits    = @(
            @{ Selector = "app=postgres"; Label = "PostgreSQL" },
            @{ Selector = "app=redis"; Label = "Redis" },
            @{ Selector = "app=kafka"; Label = "Kafka" }
        )
    },
    @{
        Name     = "Platform Services (Discovery Service, API Gateway)"
        Manifest = "k8s/02-platform-services.yaml"
        Waits    = @(
            @{ Selector = "app=discovery-service"; Label = "Discovery Service (Eureka)" },
            @{ Selector = "app=api-gateway"; Label = "API Gateway" }
        )
    },
    @{
        Name     = "Core Microservices (Identity, Order, Negotiation, Fulfillment)"
        Manifest = "k8s/03-microservices.yaml"
        Waits    = @(
            @{ Selector = "app=identity-service"; Label = "Identity Service" },
            @{ Selector = "app=order-service"; Label = "Order Service" },
            @{ Selector = "app=negotiation-service"; Label = "Negotiation Service" },
            @{ Selector = "app=fulfillment-payment-service"; Label = "Fulfillment & Payment Service" }
        )
    },
    @{
        Name     = "Frontend (React SPA)"
        Manifest = "k8s/04-frontend.yaml"
        Waits    = @(
            @{ Selector = "app=frontend"; Label = "Frontend" }
        )
    }
)

foreach ($stage in $stages) {
    Write-Info "Applying $($stage.Manifest) ($($stage.Name))..."
    & kubectl apply -f $stage.Manifest
    if ($LASTEXITCODE -ne 0) {
        Write-Err "Failed to apply $($stage.Manifest)."
        exit 1
    }
    foreach ($wait in $stage.Waits) {
        Invoke-KubectlWait -Selector $wait.Selector -Label $wait.Label -Timeout $TimeoutSeconds
    }
}
Write-Success "All Bulk Basket pods are Ready."

# --- 4. Cluster Status ---
Write-Step "4. Deployment Complete - Cluster Status"

Write-Host "`nPods in 'bulk-basket' namespace:" -ForegroundColor Cyan
& kubectl get pods -n bulk-basket -o wide

Write-Host "`nServices in 'bulk-basket' namespace:" -ForegroundColor Cyan
& kubectl get svc -n bulk-basket

# --- 5. Port Forwarding / Access Instructions ---
Write-Step "5. Application Access"

if ($PortForward) {
    Write-Info "Starting port-forwards (press Ctrl+C to stop)..."
    Write-Host "  Web Application:  http://localhost:5174" -ForegroundColor Green
    Write-Host "  API Gateway:      http://localhost:8080" -ForegroundColor Green
    Write-Host "  Eureka Dashboard: http://localhost:8761" -ForegroundColor Green

    $forwards = @(
        @{ Service = "svc/frontend"; Mapping = "5174:80" },
        @{ Service = "svc/api-gateway"; Mapping = "8080:8080" },
        @{ Service = "svc/discovery-service"; Mapping = "8761:8761" }
    )

    $procs = @()
    try {
        foreach ($fwd in $forwards) {
            $procs += Start-Process -FilePath "kubectl" -ArgumentList @("port-forward", "-n", "bulk-basket", $fwd.Service, $fwd.Mapping) -NoNewWindow -PassThru
        }
        while ($true) {
            foreach ($p in $procs) {
                if ($p.HasExited) {
                    throw "A kubectl port-forward process exited unexpectedly (exit code $($p.ExitCode))."
                }
            }
            Start-Sleep -Seconds 2
        }
    }
    finally {
        Write-Info "Stopping port-forward processes..."
        foreach ($p in $procs) {
            if ($p -and -not $p.HasExited) {
                Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue
            }
        }
    }
} else {
    Write-Host "Because the frontend calls http://localhost:8080 directly from your browser," -ForegroundColor Yellow
    Write-Host "forward both 'frontend' and 'api-gateway' (or re-run with -PortForward):" -ForegroundColor Yellow
    Write-Host "  .\deploy-docker-desktop.ps1 -SkipImageLoad -PortForward" -ForegroundColor White
    Write-Host "`nOr run these in separate terminals:" -ForegroundColor Cyan
    Write-Host "  kubectl port-forward -n bulk-basket svc/frontend 5174:80" -ForegroundColor White
    Write-Host "  kubectl port-forward -n bulk-basket svc/api-gateway 8080:8080" -ForegroundColor White
    Write-Host "  kubectl port-forward -n bulk-basket svc/discovery-service 8761:8761" -ForegroundColor White
    Write-Host "`nThen open: http://localhost:5174" -ForegroundColor Green
}
