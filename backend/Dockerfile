# syntax=docker/dockerfile:1

# 1. Construire l'application, avec le JDK
FROM eclipse-temurin:21-jdk-alpine AS construction
WORKDIR /source
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src src
# Le cache Maven reste sur la machine de construction, pas dans l'image.
# Les tests ont besoin de Docker (Testcontainers) : ils tournent avant, avec ./mvnw verify
RUN --mount=type=cache,target=/root/.m2 sh mvnw -B -q package -DskipTests
# Sépare les bibliothèques, qui changent peu, de notre code, qui change souvent
RUN java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination couches

# 2. L'image finale : Java pour exécuter, sans compilateur ni code source
FROM eclipse-temurin:21-jre-alpine
# Corrige les failles connues des paquets Alpine. La CI donne la date du jour,
# sinon le cache garderait d'anciens paquets
ARG DATE_MAJ=
RUN echo "Mise à jour ${DATE_MAJ}" && apk upgrade --no-cache
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app \
    && mkdir -p /donnees/pieces && chown -R app:app /donnees
WORKDIR /app
COPY --from=construction /source/couches/dependencies/ ./
COPY --from=construction /source/couches/spring-boot-loader/ ./
COPY --from=construction /source/couches/snapshot-dependencies/ ./
COPY --from=construction /source/couches/application/ ./
# Java adapte sa mémoire à la limite du conteneur, et s'arrête net s'il en manque : l'orchestrateur le relance
ENV SPRING_PROFILES_ACTIVE=prod \
    STOCKAGE_DOSSIER=/donnees/pieces \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+ExitOnOutOfMemoryError"
# Numéro plutôt que nom : Kubernetes peut vérifier que ce n'est pas root
USER 10001:10001
EXPOSE 8080 8081
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=6 \
    CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8081/actuator/health/readiness"]
# Forme tableau : Java reçoit directement l'ordre d'arrêt et termine les requêtes en cours
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
