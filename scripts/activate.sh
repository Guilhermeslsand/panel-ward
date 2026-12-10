#!/usr/bin/env bash

# Project root
PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# NVM configuration
export NVM_DIR="$HOME/.nvm"

if [ ! -f "$NVM_DIR/nvm.sh" ]; then
    echo "Error: NVM not found."
    return 1
fi

source "$NVM_DIR/nvm.sh" --no-use

# Node.js
if [ ! -f "$PROJECT_ROOT/.nvmrc" ]; then
    echo "Error: .nvmrc not found."
    return 1
fi

nvm use "$(cat "$PROJECT_ROOT/.nvmrc")" || return 1

# Global .NET SDK
if ! command -v dotnet >/dev/null 2>&1; then
    echo "Error: Global .NET SDK not found."
    return 1
fi

# Environment information
echo "================================"
echo "Panel Ward - Development"
echo "================================"
echo "Node.js: $(node --version)"
echo "npm:     $(npm --version)"
echo ".NET:    $(dotnet --version)"
echo "SDK:     $(command -v dotnet)"
echo "================================"