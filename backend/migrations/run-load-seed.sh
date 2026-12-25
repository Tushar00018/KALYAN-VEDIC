#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SEEDER_DIR="$SCRIPT_DIR/data-seeder"
JAR_PATH="$SEEDER_DIR/target/kalyan-vedic-seeder.jar"

if [[ ! -f "$JAR_PATH" || "${SKIP_BUILD:-false}" != "true" ]]; then
  echo "[1/2] Building Kalyan Vedic Data Seeder..."
  mvn -f "$SEEDER_DIR/pom.xml" -o package -DskipTests || mvn -f "$SEEDER_DIR/pom.xml" package -DskipTests
fi

echo "[2/2] Running Kalyan Vedic Data Seeder..."
exec java -Xms256m -Xmx1536m -jar "$JAR_PATH" "$@"
