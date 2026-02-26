FROM docker.io/eclipse-temurin:21-jdk AS build

WORKDIR /app

COPY . .

RUN ./mvnw -q install:install-file \
  -Dfile=libs/jacobitus-libreria-1.2.1.jar \
  -DgroupId=bo.firmadigital.jacobitus \
  -DartifactId=jacobitus-libreria \
  -Dversion=1.2.1 \
  -Dpackaging=jar

RUN ./mvnw clean package -DskipTests


FROM docker.io/eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/firma-java-0.0.1-SNAPSHOT.jar app.jar

ADD https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/latest/download/opentelemetry-javaagent.jar opentelemetry-javaagent.jar


EXPOSE 7171

ENV \
  OTEL_SERVICE_NAME=firma-digital-wrapper-java \
  OTEL_RESOURCE_ATTRIBUTES=service.name=firma-digital-wrapper-java,service.namespace=diploma-system,env=production \
  OTEL_EXPORTER_OTLP_PROTOCOL=grpc \
  OTEL_EXPORTER_OTLP_ENDPOINT=http://100.0.102.147:4317 \
  OTEL_LOGS_EXPORTER=otlp \
  OTEL_METRICS_EXPORTER=otlp \
  OTEL_TRACES_EXPORTER=otlp

ENTRYPOINT ["sh", "-c", "exec java -javaagent:/app/opentelemetry-javaagent.jar -cp /app/app.jar org.springframework.boot.loader.launch.PropertiesLauncher --server.port=7171 --server.address=0.0.0.0"]
