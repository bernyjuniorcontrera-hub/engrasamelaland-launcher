#!/bin/bash
# sube salida/ y el modelo a la rama ia-propia-salida
set -e
D=$(mktemp -d); cp -r salida "$D/"; mkdir -p "$D/modelo"; cp modelo/ia.pt "$D/modelo/" 2>/dev/null || true
cd "$D" && git init -q -b ia-propia-salida && git add -A && git -c user.name=ci -c user.email=ci@x commit -qm "$1"
git push -qf "https://x-access-token:${GH_TOKEN}@github.com/${GITHUB_REPOSITORY}" ia-propia-salida || echo "no subió"
