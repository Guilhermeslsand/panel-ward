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

# .NET SDK
export DOTNET_ROOT="$HOME/.dotnet/10"

if [ ! -x "$DOTNET_ROOT/dotnet" ]; then
    echo "Error: .NET SDK not found."
    return 1
fi

case ":$PATH:" in
    *":$DOTNET_ROOT:"*) ;;
    *) export PATH="$DOTNET_ROOT:$PATH" ;;
esac

# Local NuGet packages
export NUGET_PACKAGES="$PROJECT_ROOT/.cache/nuget/packages"

# Environment information
echo "================================"
echo "Panel Ward - Development"
echo "================================"
echo "Node.js: $(node --version)"
echo "npm:     $(npm --version)"
echo ".NET:    $(dotnet --version)"
echo "================================"