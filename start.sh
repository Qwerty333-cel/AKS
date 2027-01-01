#!/bin/sh
set -eu
cd "$(dirname "$0")"
jar=spring/target/campus.jar
if [ ! -f "$jar" ]; then
  jar=campus.jar
fi
if [ ! -f "$jar" ]; then
  echo 'Сначала соберите проект командой mvn clean verify.' >&2
  exit 1
fi
exec java -jar "$jar" "$@"
