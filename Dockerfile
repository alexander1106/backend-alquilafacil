# ---- Compilación ----
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

# Primero solo lo que define las dependencias: esa capa se reutiliza mientras no cambie el pom.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline

COPY src src
RUN ./mvnw -q -B -DskipTests package

# ---- Ejecución ----
FROM eclipse-temurin:17-jre
WORKDIR /app

# La app no necesita ser root.
RUN useradd --system --no-create-home app \
    && mkdir -p /app/uploads \
    && chown -R app:app /app

COPY --from=build --chown=app:app /app/target/*.jar app.jar

USER app
EXPOSE 7000

ENV SPRING_PROFILES_ACTIVE=prod \
    APP_UPLOADS_DIR=/app/uploads

ENTRYPOINT ["java", "-jar", "app.jar"]
