#!/usr/bin/env bash
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
consumer="$root/consumer-smoke"

# The consumer is not a module: install the JAR/POM before resolving it.
mvn -B -ntp -f "$root/pom.xml" install
mvn -B -ntp -f "$consumer/pom.xml" test
mvn -B -ntp -f "$consumer/pom.xml" org.apache.maven.plugins:maven-dependency-plugin:3.10.0:tree \
    -DoutputType=json -DoutputFile="$consumer/target/dependency-tree.json"
python3 "$consumer/check-dependencies.py" "$consumer/target/dependency-tree.json"
