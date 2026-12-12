#!/usr/bin/env bash
# Menjalankan aplikasi (otomatis build bila belum ada).
cd "$(dirname "$0")"
[ -d build/classes/tansy ] || ./build.sh
exec java -cp "build/classes:lib/*" tansy.Main
