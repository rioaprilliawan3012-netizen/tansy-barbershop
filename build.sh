#!/usr/bin/env bash
# Kompilasi tanpa NetBeans: butuh JDK 17+ (javac).
set -e
cd "$(dirname "$0")"
rm -rf build/classes && mkdir -p build/classes
javac -encoding UTF-8 -cp "lib/*" -d build/classes $(find src -name "*.java")
mkdir -p build/classes/tansy/sql && cp src/tansy/sql/*.sql build/classes/tansy/sql/
echo "Build selesai: build/classes"
