#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
javac -encoding UTF-8 -d "$dest" app/src/main/java/app/tuck/Sorter.java tests/SorterTest.java
java -cp "$dest" app.tuck.SorterTest
