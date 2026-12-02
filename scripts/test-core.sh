#!/usr/bin/env bash
# Compile and run the pure-Java policy tests. No Android SDK or Gradle needed.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
javac -d "$out" \
  "$root/app/src/main/java/app/searchredirect/RedirectPolicy.java" \
  "$root/app/src/main/java/app/searchredirect/Config.java" \
  "$root/app/src/main/java/app/searchredirect/GrantCommand.java" \
  "$root/app/src/main/java/app/searchredirect/TopActivityParser.java" \
  "$root/app/src/test/java/app/searchredirect/RedirectPolicyCheck.java" \
  "$root/app/src/test/java/app/searchredirect/GrantCommandCheck.java" \
  "$root/app/src/test/java/app/searchredirect/TopActivityParserCheck.java"
java -cp "$out" app.searchredirect.RedirectPolicyCheck
java -cp "$out" app.searchredirect.GrantCommandCheck
java -cp "$out" app.searchredirect.TopActivityParserCheck
