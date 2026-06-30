# Plan de Développement, Tests et Évolutions Futures

Ce document présente la planification opérationnelle (sprints), la stratégie de validation par les tests et la feuille de route des évolutions futures de la plateforme.

---

## 1. Plan de Développement (Scrum Sprints)

Le projet est découpé en **7 Sprints de 2 à 3 semaines** chacun, menant à une première version commercialisable en production (MVP+).

```
┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐   ┌──────────┐
│ Sprint 1 │──>│ Sprint 2 │──>│ Sprint 3 │──>│ Sprint 4 │──>│ Sprint 5 │──>│ Sprint 6 │──>│ Sprint 7 │
│ Socle,   │   │ Projets  │   │ Tâches,  │   │ Kanban,  │   │ Temps    │   │ Intég.   │   │ Audit,   │
│ Auth,    │   │ &        │   │ Heures & │   │ Gantt &  │   │ Réel,    │   │ IA &     │   │ Perf &   │
│ Rôles    │   │ Membres  │   │ Saisies  │   │ Doc GED  │   │ Dash     │   │ ML       │   │ Prod     │
└──────────┘   └──────────┘   └──────────┘   └──────────┘   └──────────┘   └──────────┘   └──────────┘
```

### Détail des Sprints

#### Sprint 1 : Socle Technique, Authentification et Rôles (Durée : 2 semaines)
*   *Objectifs* : Initialisation des environnements, configuration de la base PostgreSQL et de Spring Security.
*   *Fonctionnalités* : Création des tables `users`, API de login/refresh token, gestion des utilisateurs, interfaces de connexion Angular, guards de sécurité.

#### Sprint 2 : Gestion des Projets et des Équipes (Durée : 2 semaines)
*   *Objectifs* : Mettre en œuvre le module central de création de projets et l'affectation des collaborateurs.
*   *Fonctionnalités* : CRUD Projets, ajout de membres avec rôles spécifiques aux projets (Lead, Dev, QA), vue liste et détails de projets sur Angular.

#### Sprint 3 : Tâches et Feuilles de Temps (Durée : 3 semaines)
*   *Objectifs* : Offrir les capacités de planification opérationnelle et de saisie d'heures.
*   *Fonctionnalités* : CRUD Tâches (dates, priorités, assignation), sous-tâches, dépendances. Saisie des heures travaillées (`timesheets`) journalières côté employé, validation par le PM.

#### Sprint 4 : Kanban, Gantt et Gestion Documentaire (Durée : 3 semaines)
*   *Objectifs* : Rendre le suivi visuel fluide et stocker les livrables du projet.
*   *Fonctionnalités* : Tableau Kanban interactif, diagramme de Gantt avec gestion dynamique des dépendances, module d'import de fichiers liés aux projets avec versionnement sur AWS S3.

#### Sprint 5 : Collaboration Temps Réel et Tableaux de Bord (Durée : 2 semaines)
*   *Objectifs* : Améliorer la communication directe et fournir des outils d'analyse d'activité.
*   *Fonctionnalités* : Notifications push en temps réel, messagerie instantanée de projet (WebSockets), widgets KPIs (projets en retard, productivité des équipes, heures consommées).

#### Sprint 6 : Modules d'Intelligence Artificielle (Durée : 3 semaines)
*   *Objectifs* : Intégrer les fonctionnalités prédictives et génératives d'aide à la décision.
*   *Fonctionnalités* : Prédiction automatique des retards sur le Gantt, assistant IA pour la génération de résumés projets hebdomadaires, module de recommandation d'affectation des collaborateurs.

#### Sprint 7 : Audit, Optimisation des Performances et Mise en Production (Durée : 2 semaines)
*   *Objectifs* : Sécuriser la plateforme et automatiser le déploiement.
*   *Fonctionnalités* : Activation des logs d'audit complets, indexation de la base, configuration du cache Redis, préparation des manifests Kubernetes, automatisation finale de la CI/CD via GitHub Actions.

---

## 2. Stratégie de Validation par les Tests

Pour garantir la qualité du code et empêcher les régressions, nous mettons en place une pyramide des tests automatisés :

```
          /\
         /  \     E2E (Playwright)
        /----\
       /      \   Intégration (Testcontainers, MockMvc)
      /--------\
     /          \ Unitaires (JUnit 5, Mockito)
    /____________\
```

### A. Test Unitaire (JUnit 5 / Mockito - Backend Java)
Vérification isolée des règles métier dans la couche service en simulant les accès à la base de données.

```java
package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.Task;
import com.enterprise.pm.core.domain.TaskStatus;
import com.enterprise.pm.core.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskService taskService;

    private Task testTask;

    @BeforeEach
    void setUp() {
        testTask = new Task();
        testTask.setId(1L);
        testTask.setTitle("Intégration API");
        testTask.setStatus(TaskStatus.TODO);
    }

    @Test
    void testStartTask_Success() {
        // Arrange
        when(taskRepository.findById(1L)).thenReturn(Optional.of(testTask));
        when(taskRepository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        Task startedTask = taskService.startTask(1L);

        // Assert
        assertNotNull(startedTask);
        assertEquals(TaskStatus.IN_PROGRESS, startedTask.getStatus());
        verify(taskRepository, times(1)).save(testTask);
    }
}
```

### B. Test d'Intégration (Spring Boot + PostgreSQL réel via Testcontainers)
Validation de la bonne communication entre la couche Repository/Service et la base de données PostgreSQL dans un conteneur éphémère.

```java
package com.enterprise.pm.infrastructure.persistence;

import com.enterprise.pm.core.domain.Project;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
class ProjectRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void testSaveAndFindProject() {
        Project project = new Project();
        project.setName("Migration Cloud");
        
        Project saved = projectRepository.save(project);
        assertNotNull(saved.getId());
        
        Project found = projectRepository.findById(saved.getId()).orElse(null);
        assertNotNull(found);
        assertEquals("Migration Cloud", found.getName());
    }
}
```

### C. Test Bout en Bout (E2E) (Playwright - Client/Serveur)
Simule le comportement réel d'un utilisateur naviguant sur l'application web.

```javascript
// tests/e2e/login-flow.spec.ts
import { test, expect } from '@playwright/test';

test.describe('Flux de Connexion Utilisateur', () => {
  test('Devrait se connecter avec succès et accéder au dashboard', async ({ page }) => {
    // 1. Accès à la page de connexion
    await page.goto('/login');

    // 2. Remplissage du formulaire
    await page.fill('input[formcontrolname="email"]', 'john.pm@enterprise.com');
    await page.fill('input[formcontrolname="password"]', 'SecuredP@ssw0rd!');

    // 3. Soumission
    await page.click('button[type="submit"]');

    // 4. Validation de la redirection
    await expect(page).toHaveURL('/dashboard');
    await expect(page.locator('h1')).toContainText('Tableau de Bord');
  });
});
```

---

## 3. Évolutions Futures (Roadmap Technologique)

Une fois la plateforme stabilisée, les axes d'évolution prévus comprennent :

1.  **Application Mobile Multiplateforme** :
    *   Développement d'un client mobile avec **Flutter** ou **Ionic** (réutilisant les APIs REST existantes) pour permettre aux collaborateurs de saisir leurs feuilles de temps sur le terrain et de recevoir des notifications push mobiles.
2.  **Architecture Microservices** :
    *   Migration du monolithe vers une architecture distribuée sous forme de microservices autonomes pour découper les domaines : `Auth-Service`, `Project-Service`, `Timesheet-Service`, `Document-Service` et `AI-Service` gérés avec Spring Cloud et Apache Kafka pour la communication asynchrone par événements.
3.  **Partitionnement Multi-Tenant (SaaS Premium)** :
    *   Migration vers une architecture *database-per-tenant* ou à schéma séparé par entreprise cliente pour garantir une isolation logique absolue des données en base PostgreSQL.
4.  **Intégrations Tiers (Écosystème d'Entreprise)** :
    *   *Collaboration* : Synchronisation bi-directionnelle avec Slack et Microsoft Teams pour diffuser les notifications de projets.
    *   *Calendriers* : Intégration Outlook/Google Calendar pour exporter automatiquement les jalons et les tâches à faire.
    *   *ERP & Facturation* : Connecteurs avec SAP, Odoo, ou QuickBooks pour synchroniser le temps passé déclaré par les employés avec la facturation des clients.
