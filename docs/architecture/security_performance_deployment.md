# Sécurité, Performance & Déploiement

Ce document détaille les mesures de sécurité implémentées, la stratégie d'optimisation des performances, ainsi que l'infrastructure de déploiement conteneurisée.

---

## 1. Sécurité et Protection (OWASP Top 10)

La plateforme intègre des défenses natives contre les vulnérabilités les plus courantes de la sécurité applicative (OWASP Top 10) :

### Protection Contre les Principales Menaces
*   **Injections (SQL, Commandes, NoSQL)** : Utilisation exclusive de requêtes paramétrées via Spring Data JPA. Les saisies utilisateur sont nettoyées et encodées avant affichage.
*   **Authentification Défaillante** : Mots de passe chiffrés à l'aide de l'algorithme fort `BCryptPasswordEncoder` (facteur de coût de 12). Lockout automatique du compte après 5 tentatives de connexion erronées consécutives pour bloquer le *Brute Force*.
*   **Exposition de Données Sensibles** : Communication chiffrée de bout en bout via TLS 1.3. Chiffrement AES-256 en stockage (côté AWS S3).
*   **Contrôle d'Accès Défaillant (Broken Object Level Authorization - BOLA)** : Chaque requête API effectue une vérification double au niveau JPA : l'utilisateur doit non seulement avoir le rôle (ex. Chef de Projet), mais il doit aussi appartenir au projet concerné par l'entité demandée (vérification via `@PreAuthorize` et clauses `WHERE` restrictives).
*   **Cross-Site Scripting (XSS)** : Le framework Angular intègre par défaut une politique stricte d'échappement des balises HTML. Les en-têtes HTTP de sécurité (`Content-Security-Policy`) sont configurés sur le reverse proxy Nginx.
*   **Cross-Site Request Forgery (CSRF)** : Comme le backend est stateless et n'utilise pas de cookies de session classiques pour stocker le JWT, la vulnérabilité CSRF est minimisée. Pour le Refresh Token stocké en Cookie HttpOnly, les attributs `SameSite=Strict` et `Secure` sont activés.
*   **Limitation des requêtes (Rate Limiting)** : Configuration d'un filtre de limitation de débit par adresse IP avec **Bucket4j** (limité à 100 requêtes par minute pour les APIs standards et 5 requêtes par minute pour l'authentification).

---

## 2. Optimisation des Performances

### Stratégie de Caching avec Redis
Les données fréquemment lues et peu modifiées sont mises en cache pour soulager la base de données PostgreSQL :
*   *Données cachées* : Liste des rôles et permissions globaux, métadonnées des projets archivés, configurations système, et profils utilisateur de base.
*   *Invalidation de Cache* : Utilisation des annotations `@Cacheable` et `@CacheEvict` de Spring. Par exemple, toute modification ou création de tâche invalide le cache des indicateurs du projet concerné.

### Optimisation SQL et JPA (Élimination du N+1 Query Problem)
Pour éviter de générer $N+1$ requêtes SQL lors de la récupération des tâches d'un projet avec leurs dépendances ou assignés, nous exploitons :
1.  **Spring Data EntityGraphs** : Déclaration des associations à charger de manière gourmande (*Eager*) uniquement pour les requêtes cibles.
2.  **Requêtes JPQL avec JOIN FETCH** :

```java
@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {
    @Query("SELECT t FROM Task t LEFT JOIN FETCH t.assignee LEFT JOIN FETCH t.dependencies WHERE t.project.id = :projectId")
    List<Task> findAllByProjectIdWithAssigneeAndDependencies(@Param("projectId") Long projectId);
}
```

### Lazy Loading Angular
Le bundle Angular est divisé en sous-modules chargés uniquement lorsque l'utilisateur navigue vers la fonctionnalité correspondante, limitant le poids de l'application à moins de 2 Mo au chargement initial.

---

## 3. Conteneurisation et Déploiement

### Dockerfile - Backend Spring Boot (Multi-Stage Build)

```dockerfile
# Étape 1 : Construction de l'application
FROM maven:3.9.6-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Étape 2 : Image d'exécution minimale optimisée
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### Dockerfile - Frontend Angular (Multi-Stage Build)

```dockerfile
# Étape 1 : Construction de l'application Angular
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build -- --configuration=production

# Étape 2 : Serveur de production web (Nginx)
FROM nginx:1.25-alpine
COPY --from=build /app/dist/enterprise-pm/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

---

## 4. Docker Compose pour le Développement Local

Le fichier `docker-compose.yml` permet de lancer l'intégralité de l'environnement de développement en une seule commande `docker compose up -d` :

```yaml
version: '3.8'

services:
  postgres:
    image: postgres:16-alpine
    container_name: pm-postgres
    environment:
      POSTGRES_DB: project_management_db
      POSTGRES_USER: dev_user
      POSTGRES_PASSWORD: dev_password
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U dev_user -d project_management_db"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7-alpine
    container_name: pm-redis
    ports:
      - "6379:6379"

  minio:
    image: minio/minio
    container_name: pm-s3-local
    ports:
      - "9000:9000"
      - "9001:9001"
    environment:
      MINIO_ROOT_USER: minio_admin
      MINIO_ROOT_PASSWORD: minio_password
    command: server /data --console-address ":9001"

  backend:
    build:
      context: ./backend
    container_name: pm-backend
    ports:
      - "8080:8080"
    environment:
      - SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/project_management_db
      - SPRING_DATASOURCE_USERNAME=dev_user
      - SPRING_DATASOURCE_PASSWORD=dev_password
      - SPRING_REDIS_HOST=redis
    depends_on:
      postgres:
        condition: service_healthy
      redis:
        condition: service_started

volumes:
  pgdata:
```

---

## 5. Pipeline CI/CD (GitHub Actions)

Ce workflow automatise le build, le passage des tests unitaires et le déploiement sur chaque push sur la branche `main` :

```yaml
# .github/workflows/ci-cd-pipeline.yml
name: CI/CD Enterprise Project Management

on:
  push:
    branches: [ main ]
  pull_request:
    branches: [ main ]

jobs:
  test-backend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 21
        uses: actions/setup-java@v4
        with:
          java-version: '21'
          distribution: 'temurin'
          cache: maven
      - name: Build and Run Backend Tests
        run: |
          cd backend
          mvn clean test

  test-frontend:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up Node.js
        uses: actions/setup-node@v4
        with:
          node-version: '20'
          cache: 'npm'
          cache-dependency-path: frontend/package-lock.json
      - name: Install dependencies and Run Lint & Tests
        run: |
          cd frontend
          npm ci
          npm run lint
          npm run test -- --watch=false --browsers=ChromeHeadless

  build-and-push-docker:
    needs: [test-backend, test-frontend]
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Log in to Docker Hub
        uses: docker/login-action@v3
        with:
          username: ${{ secrets.DOCKER_HUB_USERNAME }}
          password: ${{ secrets.DOCKER_HUB_ACCESS_TOKEN }}
      
      - name: Build & Push Backend Image
        run: |
          docker build -t enterprise/pm-backend:latest ./backend
          docker push enterprise/pm-backend:latest
          
      - name: Build & Push Frontend Image
        run: |
          docker build -t enterprise/pm-frontend:latest ./frontend
          docker push enterprise/pm-frontend:latest
```
