#!/usr/bin/env sh
# Minimal wrapper bootstrap: uses system gradle if available.
DIR="$(cd "$(dirname "$0")" && pwd)"
if [ -x "$DIR/gradle/wrapper/gradle-wrapper.jar" ]; then
  exec java -jar "$DIR/gradle/wrapper/gradle-wrapper.jar" "$@"
fi
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
echo "Gradle not found. Install Gradle or add gradle-wrapper.jar." >&2
exit 1
