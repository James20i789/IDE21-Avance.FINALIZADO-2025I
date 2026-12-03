#!/usr/bin/env bash
set -euo pipefail

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
temporal="$(mktemp -d "${TMPDIR:-/tmp}/ide21.XXXXXXXX")"
trap 'rm -rf -- "$temporal"' EXIT

if [[ -n "${JAVA_HOME:-}" ]]; then
    herramientas="$JAVA_HOME/bin/"
else
    herramientas=''
fi

mkdir -p "$temporal/clases" "$temporal/pruebas"
"${herramientas}javac" --release 21 -encoding UTF-8 -Xlint:all -Werror \
    -d "$temporal/clases" src/ide21/*.java
"${herramientas}jar" --create --file "$temporal/ide21-reservas.jar" --main-class ide21.Aplicacion \
    --date=2025-01-01T00:00:00Z -C "$temporal/clases" .

"${herramientas}javac" --release 21 -encoding UTF-8 -Xlint:all -Werror \
    -cp "$temporal/clases" -d "$temporal/pruebas" test/ide21/*.java
"${herramientas}java" -cp "$temporal/clases:$temporal/pruebas" ide21.PruebasIntegracion "$temporal"

mkdir -p dist
cp -- "$temporal/ide21-reservas.jar" dist/
(
    cd dist
    if command -v sha256sum >/dev/null; then
        sha256sum ide21-reservas.jar
    else
        shasum -a 256 ide21-reservas.jar
    fi > ide21-reservas.jar.sha256
)
