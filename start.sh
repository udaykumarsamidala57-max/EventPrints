#!/bin/sh
# Railway supplies PORT: point Tomcat's HTTP connector at it, then start Tomcat in the foreground.
set -e
sed -i "s/port=\"8080\"/port=\"${PORT:-8080}\"/" /usr/local/tomcat/conf/server.xml
exec /usr/local/tomcat/bin/catalina.sh run
