#!/bin/sh
JAVA_HOME="/usr/lib64/jvm/jre-21"
JAVACMD="$JAVA_HOME/bin/java"

exec "$JAVACMD" -classpath "./libs/*" org.openjdk.jmh.Main "$@"
