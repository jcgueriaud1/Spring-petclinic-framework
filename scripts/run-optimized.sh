#!/usr/bin/env bash
# Runs the production build with a small memory footprint and a fast startup.
#
#   mvn clean package
#   scripts/run-optimized.sh            # the first run trains the class data sharing archive
#
# What it does:
#   1. Training run: starts the application with -XX:ArchiveClassesAtExit, opens a view, and stops it. The JVM
#      writes the classes it loaded to target/app.jsa.
#   2. Starts the application with that archive and the JVM flags below.
#
# The archive is only valid for the same JVM and the same jars: the script trains it again when the jar is newer.
#
# Environment: JAVA (default java), JVM_FLAGS (replaces the defaults below), PORT (default 8080).
set -euo pipefail
cd "$(dirname "$0")/.."
jar=target/spring-petclinic-vaadin-1.0.0-SNAPSHOT.jar
jsa=target/app.jsa
java=${JAVA:-java}

# Serial GC: no GC threads and the smallest bookkeeping. 128 MB heap: about 25 MB is live with 16 active users;
# with 64 MB, collections are frequent enough to double the 99th percentile. 64 MB of code cache leaves room
# for the C2 compiler. To trade throughput for memory, add -XX:TieredStopAtLevel=1 (C1 only): about 120 MB
# less after load, but half the views per second at 16 users.
default_flags="-XX:+UseSerialGC -Xms32m -Xmx128m -Xss512k -XX:MaxMetaspaceSize=128m \
 -XX:ReservedCodeCacheSize=64m -XX:+UseStringDeduplication"
flags=${JVM_FLAGS:-$default_flags}

if [ ! -f $jsa ] || [ "$jar" -nt $jsa ]; then
  echo "Training the class data sharing archive..."
  rm -f $jsa
  $java $flags -XX:ArchiveClassesAtExit=$jsa -jar "$jar" --server.port=8099 > target/cds-training.log 2>&1 &
  pid=$!
  for _ in $(seq 100); do curl -sf -o /dev/null http://localhost:8099/vets && break; sleep 0.2; done
  kill $pid; wait $pid || true
fi

exec $java $flags -XX:SharedArchiveFile=$jsa -Xshare:auto -jar "$jar" --server.port=${PORT:-8080} "$@"
