# =============================================================================
# Etapa 1: Compilación Multi-módulo Maven (Java 17)
# =============================================================================
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY vetcare-common/pom.xml vetcare-common/pom.xml
COPY ms-pacientes/pom.xml ms-pacientes/pom.xml
COPY ms-agenda/pom.xml ms-agenda/pom.xml
COPY ms-historia-clinica/pom.xml ms-historia-clinica/pom.xml
COPY ms-farmacia/pom.xml ms-farmacia/pom.xml
COPY ms-facturacion/pom.xml ms-facturacion/pom.xml
COPY vetcare-web/pom.xml vetcare-web/pom.xml

COPY vetcare-common/src vetcare-common/src
COPY ms-pacientes/src ms-pacientes/src
COPY ms-agenda/src ms-agenda/src
COPY ms-historia-clinica/src ms-historia-clinica/src
COPY ms-farmacia/src ms-farmacia/src
COPY ms-facturacion/src ms-facturacion/src
COPY vetcare-web/src vetcare-web/src

RUN chmod +x mvnw && ./mvnw -B clean package -DskipTests

# =============================================================================
# Etapa 2: Imagen de Ejecución Ligera (Java 17 JRE)
# =============================================================================
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=builder /app/ms-pacientes/target/ms-pacientes-1.jar ./ms-pacientes.jar
COPY --from=builder /app/ms-agenda/target/ms-agenda-1.jar ./ms-agenda.jar
COPY --from=builder /app/ms-historia-clinica/target/ms-historia-clinica-1.jar ./ms-historia-clinica.jar
COPY --from=builder /app/ms-farmacia/target/ms-farmacia-1.jar ./ms-farmacia.jar
COPY --from=builder /app/ms-facturacion/target/ms-facturacion-1.jar ./ms-facturacion.jar
COPY --from=builder /app/vetcare-web/target/vetcare-web-1.jar ./vetcare-web.jar

# Script de arranque - FIX v2:
# (1) RENDER_PORT se guarda ANTES de cualquier asignacion de PORT para los microservicios
# (2) vetcare-web arranca INMEDIATAMENTE (sin sleep) para que Render detecte el puerto
# (3) Microservicios usan -Dserver.port en lugar de PORT=NNNN para no pisar la variable
RUN printf '#!/bin/sh\n\
set -e\n\
RENDER_PORT="${PORT:-8080}"\n\
JVM_OPTS="-XX:+UseSerialGC -Xms48m -Xmx96m -Xss256k -XX:TieredStopAtLevel=1"\n\
if [ -n "$APP_MODULE" ] && [ "$APP_MODULE" != "ALL" ]; then\n\
  echo "Iniciando modulo individual: $APP_MODULE en puerto $RENDER_PORT"\n\
  exec java $JVM_OPTS -Dserver.port=$RENDER_PORT -jar "/app/${APP_MODULE}.jar"\n\
else\n\
  echo "Iniciando microservicios VetCare en background (8081-8085)..."\n\
  java $JVM_OPTS -Dserver.port=8081 -jar /app/ms-pacientes.jar &\n\
  java $JVM_OPTS -Dserver.port=8082 -jar /app/ms-agenda.jar &\n\
  java $JVM_OPTS -Dserver.port=8083 -jar /app/ms-historia-clinica.jar &\n\
  java $JVM_OPTS -Dserver.port=8084 -jar /app/ms-farmacia.jar &\n\
  java $JVM_OPTS -Dserver.port=8085 -jar /app/ms-facturacion.jar &\n\
  echo "Iniciando vetcare-web en puerto $RENDER_PORT (arranque inmediato)..."\n\
  exec java $JVM_OPTS -Dserver.port=$RENDER_PORT -jar /app/vetcare-web.jar\n\
fi\n' > /app/entrypoint.sh && chmod +x /app/entrypoint.sh

EXPOSE 8080
ENTRYPOINT ["/app/entrypoint.sh"]
