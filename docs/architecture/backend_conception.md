# Conception Backend (Spring Boot 3.x / Java 21)

Ce document décrit l'organisation du code, la sécurité, l'authentification et l'architecture des API REST pour la partie backend de la plateforme de gestion de projet.

---

## 1. Structure Globale des Packages (Architecture en Couches)

Le projet adopte un découpage logique et modulaire pour respecter la séparation des préoccupations :

```
com.enterprise.pm
├── config/                 # Configurations transverses (Spring Security, Cors, Cache, OpenAPI)
├── core/                   # Logique Métier Fondamentale (indépendante de l'infrastructure)
│   ├── domain/             # Entités du Domaine (Règles métiers internes)
│   ├── exception/          # Exceptions Métier personnalisées
│   ├── repository/         # Interfaces de persistance (Inversion de dépendance)
│   └── service/            # Services Applicatifs (UseCase orchestrateurs)
├── infrastructure/         # Détails d'implémentation (Spring-specific, DB, Libs)
│   ├── persistence/        # Entités JPA, Repositories Spring Data, Adapteurs
│   ├── security/           # Filtres JWT, Implémentations UserDetails, Encrage de mots de passe
│   ├── web/                # Contrôleurs REST, DTOs, Mappers, Exception Handler
│   └── external/           # Appels API externes, services d'IA, Cloud Storage (S3)
└── EnterprisePmApplication.java
```

---

## 2. Authentification & Sécurité (Spring Security 6 & JWT)

La sécurité repose sur un modèle **stateless** basé sur des jetons **JWT (JSON Web Token)** pour l'authentification, accompagnés d'un mécanisme de **Refresh Token** stocké de façon sécurisée.

### Mécanisme JWT et Refresh Token
1.  **AccessToken** : Durée de vie courte (e.g., 15 minutes), transmis dans le header HTTP `Authorization: Bearer <Token>`. Il contient le sujet (email), les rôles de l'utilisateur et les permissions associés.
2.  **RefreshToken** : Durée de vie longue (e.g., 7 jours), persisté en base de données avec statut de révocation, transmis soit par cookie HTTP-Only sécurisé (recommandé) soit via le corps de réponse. Il permet de régénérer un AccessToken sans ressaisir les identifiants.

### Exemple d'implémentation de la Configuration de Sécurité (Spring Security 6)

```java
package com.enterprise.pm.config;

import com.enterprise.pm.infrastructure.security.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Permet @PreAuthorize("hasRole('ADMIN')") au niveau des controlleurs/services
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable) // Désactivé car API Stateless (JWT)
            .cors(cors -> cors.configure(http)) // Configuré via la source d'URL Cors
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/auth/**").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .anyRequest().authenticated()
            )
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authenticationProvider(authenticationProvider)
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

---

## 3. Conception Logicielle : DTO, Mapper, Exception Handling & Validation

### DTOs et Mappers
Pour éviter d'exposer directement nos entités de base de données à l'API externe, nous utilisons des **DTO (Data Transfer Objects)** matérialisés par des `record` Java 21 (qui fournissent l'immutabilité et un code propre) et des convertisseurs configurés via **MapStruct**.

```java
// Exemple de DTO Task
package com.enterprise.pm.infrastructure.web.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record TaskCreateRequest(
    @NotBlank(message = "Le titre est obligatoire")
    String title,
    
    String description,
    
    @NotNull(message = "La date de début est obligatoire")
    @FutureOrPresent(message = "La date de début doit être dans le présent ou le futur")
    LocalDate startDate,
    
    @NotNull(message = "La date de fin est obligatoire")
    LocalDate endDate,
    
    @NotNull(message = "La priorité est obligatoire")
    String priority,
    
    @NotNull(message = "L'ID du projet est obligatoire")
    Long projectId,
    
    Long assigneeId
) {}
```

### Gestion Globale des Exceptions
Toutes les exceptions sont interceptées par un gestionnaire d'exceptions global qui retourne une réponse standardisée et propre aux clients HTTP :

```java
package com.enterprise.pm.infrastructure.web.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Gestion des erreurs de validation des DTOs (@Valid)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.BAD_REQUEST.value());
        
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            errors.put(error.getField(), error.getDefaultMessage())
        );
        body.put("errors", errors);
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }

    // Gestion des exceptions métier (ex: Ressource non trouvée)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Not Found");
        body.put("message", ex.getMessage());
        return new ResponseEntity<>(body, HttpStatus.NOT_FOUND);
    }
}
```

---

## 4. Documentation API REST (Swagger/OpenAPI 3)

Tous les endpoints suivent les conventions RESTful avec des codes de retour standardisés (200 OK, 201 Created, 204 No Content, 400 Bad Request, 401 Unauthorized, 403 Forbidden, 404 Not Found, 500 Internal Server Error).

### Spécification des Endpoints Majeurs

| Méthode | URL | Description | Rôles Autorisés | Corps Requête | Réponse (Succès) | Erreurs Communes |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **POST** | `/api/v1/auth/login` | Authentification utilisateur | Tous (Public) | `{email, password}` | `200` : `{accessToken, refreshToken, user}` | `401 Unauthorized` |
| **POST** | `/api/v1/auth/refresh` | Rafraîchissement du JWT | Tous (Public) | `{refreshToken}` | `200` : `{accessToken, refreshToken}` | `400 Bad Request` |
| **GET** | `/api/v1/projects` | Liste paginée de projets | ADMIN, DIRECTOR, PM, EMPLOYEE | Aucun (Query params: `page`, `size`) | `200` : `Page<ProjectDTO>` | `401 Unauthorized` |
| **POST** | `/api/v1/projects` | Création d'un projet | ADMIN, PM | `ProjectCreateRequest` | `201` : `ProjectDTO` | `400 Bad Request` |
| **GET** | `/api/v1/projects/{id}`| Détails d'un projet | Membres du projet | Aucun | `200` : `ProjectDetailsDTO` | `404 Not Found` |
| **POST** | `/api/v1/tasks` | Création d'une tâche | PM | `TaskCreateRequest` | `201` : `TaskDTO` | `400`, `403` |
| **PUT** | `/api/v1/tasks/{id}` | Mise à jour d'une tâche | PM, EMPLOYEE (Assigné) | `TaskUpdateRequest` | `200` : `TaskDTO` | `400`, `404` |
| **POST** | `/api/v1/timesheets` | Saisie de temps passé | EMPLOYEE | `TimesheetCreateRequest`| `201` : `TimesheetDTO` | `400 Bad Request` |
| **GET** | `/api/v1/analytics/dashboard`| Statistiques et indicateurs | PM, DIRECTOR | Aucun (Filtres optionnels) | `200` : `DashboardStatsDTO` | `403 Forbidden` |

---

## 5. Politique de Logging (SLF4J / Logback)

Pour assurer la traçabilité en production sans polluer les fichiers logs :
1.  **Format Standardisé** : Utilisation du format JSON pour simplifier la collecte et l'analyse par des collecteurs comme Logstash/Fluentd (pile ELK/PLG).
2.  **Niveaux de log** :
    *   `INFO` : Suivi du démarrage de l'application, création d'entités majeures (projet, utilisateur).
    *   `WARN` : Tentatives de connexion échouées répétées, requêtes lentes détectées.
    *   `ERROR` : Exceptions non interceptées (500), échecs d'écriture en base de données, défaillances de services tiers (S3, IA).
3.  **Logs d'Audit métier** : Les modifications sensibles sont historisées à part dans la table `audit_logs` (et non uniquement dans les logs de la console).
