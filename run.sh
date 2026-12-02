#!/usr/bin/env bash
# Runs an example: ./run.sh 1 [--api-key=your_key]   (no number: shows the list)
cd "$(dirname "$0")" || exit 1
exec mvn -q compile exec:java -Dexec.args="$*"
