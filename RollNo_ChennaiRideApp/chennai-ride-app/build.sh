#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
javac --release 17 -encoding UTF-8 -d out -sourcepath src src/com/ridehailing/app/ChennaiRideApp.java src/com/ridehailing/check/SelfCheck.java
case "${1:-demo}" in
  check) exec java -Dfile.encoding=UTF-8 -cp out com.ridehailing.check.SelfCheck ;;
  menu|demo) exec java -Dfile.encoding=UTF-8 -cp out com.ridehailing.app.ChennaiRideApp "${1:-demo}" ;;
  *) echo "Use ./build.sh [demo|check|menu]" >&2; exit 2 ;;
esac
