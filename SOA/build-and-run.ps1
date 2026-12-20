# Use the same project name, .env and volumes as the root Compose entry point.
$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    if (-not (Test-Path ".env")) {
        throw "Initialize .env first with ./scripts/init-env.sh in Git Bash or WSL (see README.md)."
    }
    docker compose up -d --build
    if ($LASTEXITCODE -ne 0) {
        throw "Docker Compose could not start the course platform."
    }
    docker compose ps
} finally {
    Pop-Location
}
