#!/usr/bin/env bash
# Runs the production build with a small memory footprint and a fast startup.
#
#   mvn clean package -Pproduction
#   scripts/run-optimized.sh            # first run extracts the jar and trains the class data sharing archive
#
# What it does:
#   1. Extracts the Spring Boot jar (java -Djarmode=tools extract): the classes load from plain jars on the
#      class path instead of nested jars, which is faster and is what class data sharing needs.
#   2. Training run: starts the application once with -XX:ArchiveClassesAtExit and stops it when the context
#      is refreshed. The JVM writes the classes it loaded to app.jsa.
#   3. Starts the application with that archive and the JVM flags below.
#
# The archive is only valid for the same JVM and the same jars: delete target/optimized after a new build
# (the script does it when the jar is newer than the archive).
#
# Environment: JAVA (default java), JVM_FLAGS (replaces the defaults below), PORT (default 8080).
set -euo pipefail
cd "$(dirname "$0")/.."
jar=$(ls target/spring-petclinic-vaadin-*.jar | grep -v -- '-plain' | head -1)
dir=target/optimized
java=${JAVA:-java}

# Serial GC: no GC threads and the smallest bookkeeping. 64 MB heap: the application with 16 active users
# stays under 40 MB of live data. C1 only (TieredStopAtLevel=1): about 60 MB less native memory for compiled
# code and compiler threads, at a cost in peak throughput (see docs/performance.md).
default_flags="-XX:+UseSerialGC -Xms32m -Xmx64m -Xss512k -XX:MaxMetaspaceSize=128m \
 -XX:TieredStopAtLevel=1 -XX:ReservedCodeCacheSize=32m -XX:+UseStringDeduplication"
flags=${JVM_FLAGS:-$default_flags}

if [ ! -f $dir/app.jsa ] || [ "$jar" -nt $dir/app.jsa ]; then
  rm -rf $dir
  $java -Djarmode=tools -jar "$jar" extract --destination $dir
  mv $dir/$(basename "$jar") $dir/app.jar
  echo "Training the class data sharing archive..."
  $java $flags -XX:ArchiveClassesAtExit=$dir/app.jsa -Dspring.context.exit=onRefresh \
    -jar $dir/app.jar --spring.profiles.active=prod --server.port=0 > $dir/training.log 2>&1
fi

exec $java $flags -XX:SharedArchiveFile=$dir/app.jsa -Xshare:auto \
  -jar $dir/app.jar --spring.profiles.active=prod --server.port=${PORT:-8080} "$@"
