#!/bin/sh
DIR="$(cd "$(dirname "$0")" && pwd)"

exec java \
  -Dgradle.user.home="$DIR/.gradle" \
  -classpath "$DIR/gradle/wrapper/gradle-wrapper.jar" \
  org.gradle.wrapper.GradleWrapperMain \
  "$@"
