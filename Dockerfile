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

# Script de arranque:
# - Si APP_MODULE está definido (ej. ms-pacientes o vetcare-web), inicia solo ese módulo en $PORT.
# - Si APP_MODULE no está definido (o es ALL), inicia los 5 microservicios en 8081..8085 y vetcare-web en $PORT.
RUN printf '#!/bin/sh\n\
set -e\n\
JVM_OPTS="-XX:+UseSerialGC -Xms32m -Xmx64m -Xss256k -XX:TieredStopAtLevel=1"\n\
if [ -n "$APP_MODULE" ] && [ "$APP_MODULE" != "ALL" ]; then\n\
  echo "Iniciando módulo individual: $APP_MODULE en puerto ${PORT:-8080}"\n\
  exec java $JVM_OPTS -Dserver.port=${PORT:-8080} -jar "/app/${APP_MODULE}.jar"\n\
else\n\
  echo "Iniciando ecosistema completo VetCare (5 microservicios + vetcare-web)..."\n\
  PORT=8081 java $JVM_OPTS -jar /app/ms-pacientes.jar &\n\
  sleep 4\n\
  PORT=8082 java $JVM_OPTS -jar /app/ms-agenda.jar &\n\
  PORT=8083 java $JVM_OPTS -jar /app/ms-historia-clinica.jar &\n\
  PORT=8084 java $JVM_OPTS -jar /app/ms-farmacia.jar &\n\
  PORT=8085 java $JVM_OPTS -jar /app/ms-facturacion.jar &\n\
  sleep 6\n\
  echo "Iniciando vetcare-web en puerto ${PORT:-8080}..."\n\
  exec java $JVM_OPTS -Dserver.port=${PORT:-8080} -jar /app/vetcare-web.jar\n\
fi\n' > /app/entrypoint.sh && chmod +x /app/entrypoint.sh

EXPOSE 8080
ENTRYPOINT ["/app/entrypoint.sh"]
