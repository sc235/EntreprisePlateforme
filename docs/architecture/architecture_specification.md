# Spécification de l'Architecture Logicielle - Plateforme SaaS d'Entreprise de Gestion de Projets

Ce document présente la vision globale, l'analyse des besoins, l'architecture logicielle et la modélisation UML de la plateforme de gestion de projets d'entreprise (*Enterprise Project Management Platform*).

---

## 1. Analyse du Problème

### Problème Métier et Contexte
Dans les organisations modernes, la réussite des projets dépend de la fluidité de la communication, de la visibilité des indicateurs et de l'alignement des ressources. Pourtant, la majorité des entreprises font face aux défis suivants :
*   **Fragmentation des outils** : Utilisation de multiples applications non intégrées (e.g., tableurs pour le suivi, emails pour la communication, stockage cloud tiers pour les documents). Cela crée des ruptures de flux et des pertes d'informations.
*   **Manque de visibilité en temps réel** : Les directeurs et chefs de projet reçoivent des rapports manuels obsolètes, rendant impossible la détection proactive des dérives de planning.
*   **Gestion inefficace des ressources** : Surcharge ou sous-utilisation des collaborateurs par manque d'une vision consolidée de la charge de travail globale de l'entreprise.
*   **Perte de traçabilité** : Difficulté à suivre l'historique des modifications, les versions de livrables et les décisions clés prises au cours d'un projet.

### Valeur Ajoutée de la Plateforme
La plateforme apporte une solution unifiée en se positionnant comme un produit SaaS robuste et évolutif :
*   **Centralisation** : Un point d'accès unique pour les projets, tâches, fichiers et conversations.
*   **Décisionnel piloté par les données** : Tableaux de bord automatiques et en temps réel avec des indicateurs de performance (KPI).
*   **Garantie de livraison** : Systèmes d'alertes prédictives (notamment basés sur l'IA) pour identifier les goulets d'étranglement et les risques de retard.
*   **Sécurité et Conformité d'Entreprise** : Gestion rigoureuse des rôles (RBAC), chiffrement des documents et journalisation d'audit complète.

---

## 2. Étude des Besoins

### Besoins Fonctionnels (BF)
La plateforme offre les fonctionnalités clés suivantes :
1.  **Gestion Multi-Projets** : Création, modification, archivage de projets avec gestion de cycles de vie (Initialisation, Planification, En cours, En revue, Clôturé).
2.  **Gestion des Tâches** : Planification de tâches, sous-tâches, assignation, dépendances (liens de précédence), dates d'échéance et niveaux de priorité.
3.  **Suivi du Temps et de l'Avancement** : Saisie des feuilles de temps (*timesheets*), suivi de la progression globale automatique par calcul d'avancement des tâches.
4.  **Collaboration et Communication** : Messagerie instantanée intégrée par canal de projet, fils de discussion sur les tâches, commentaires et mentions.
5.  **Gestion Documentaire (Ged)** : Dépôt sécurisé de livrables de projet avec versioning, catégorisation et métadonnées.
6.  **Tableau de Bord et Rapports** : Analyse de performance, KPI de productivité, charge de travail des employés, diagrammes de Gantt dynamiques.
7.  **Gestion des Utilisateurs et Rôles** : Modèle RBAC (Role-Based Access Control) complet.

### Besoins Non Fonctionnels (BNF)
*   **Sécurité** : Authentification forte via JWT, double facteur optionnel, chiffrement des données au repos (AES-256) et en transit (TLS 1.3), conformité RGPD.
*   **Disponibilité et Résilience** : Taux de disponibilité cible de 99.9% avec architecture tolérante aux pannes (réplication de base de données, basculement automatique).
*   **Évolutivité (Scalability)** : Capacité à gérer une croissance linéaire du volume d'utilisateurs et de projets grâce à un backend stateless scalable horizontalement.
*   **Performance / Temps de Réponse** : Temps de réponse des API REST < 200ms pour les requêtes standards, gestion asynchrone des tâches lourdes.
*   **Ergonomie et UX** : Interface responsive, accessible (norme WCAG 2.1 AA), temps d'apprentissage minimal.

### Contraintes Techniques et Hypothèses
*   Frontend : Framework Angular, Angular Material, RxJS.
*   Backend : Java 21, Spring Boot 3.x, Spring Security (JWT), Spring Data JPA/Hibernate.
*   Base de données : PostgreSQL 16+.
*   Le déploiement initial cible des conteneurs Docker via Kubernetes pour assurer la scalabilité.

---

## 3. Identification des Acteurs

La plateforme distingue 5 rôles principaux, chacun associé à un niveau d'accès et à des responsabilités précises :

```mermaid
graph TD
    Admin[Administrateur] -->|Gère| Organization[Paramètres globaux & Licences]
    Director[Directeur / Executive] -->|Supervise| Business[KPIs globaux & Budgets]
    PM[Chef de Projet] -->|Pilote| Project[Planning, Tâches & Allocations]
    Employee[Employé / Membre d'Équipe] -->|Exécute| Tasks[Tâches, Timesheets & Collaboration]
    Client[Client / Stakeholder] -->|Consulte| Status[Rapports, Livrables & Commentaires]
```

### Profils Détaillés

1.  **Administrateur (System/Tenant Admin)**
    *   *Rôle* : Gestionnaire technique de la plateforme.
    *   *Responsabilités* : Gestion du catalogue d'entreprises (multi-tenant), provisionnement des comptes, gestion des licences SaaS, configuration des intégrations système, audit général de sécurité.
2.  **Directeur (Director / C-Level)**
    *   *Rôle* : Décideur et sponsor stratégique.
    *   *Responsabilités* : Vision transversale de tous les projets, validation budgétaire, prise de décision à partir des rapports consolidés, analyse macro de la productivité de l'entreprise.
3.  **Chef de Projet (Project Manager - PM)**
    *   *Rôle* : Planificateur et garant opérationnel.
    *   *Responsabilités* : Création des projets, définition des jalons, assignation des tâches, gestion de la charge des équipes, contrôle de la qualité des livrables et du respect des échéances.
4.  **Employé (Team Member / Contributor)**
    *   *Rôle* : Réalisateur opérationnel.
    *   *Responsabilités* : Mise à jour quotidienne du statut de ses tâches, enregistrement du temps passé, signalement des blocages, collaboration documentaire et technique.
5.  **Client (External Collaborator)**
    *   *Rôle* : Observateur externe autorisé.
    *   *Responsabilités* : Visualisation en lecture seule des jalons d'un projet spécifique, soumission de commentaires, approbation de livrables lors des phases de recette.

---

## 4. Cas d'Utilisation (Use Cases)

### Diagramme de Cas d'Utilisation Global

```mermaid
usecaseDiagram
    actor "Administrateur" as Admin
    actor "Chef de Projet" as PM
    actor "Employé" as Employee
    actor "Client" as Client

    rectangle "Plateforme de Gestion de Projets" {
        usecase "Gérer les Utilisateurs & Rôles" as UC1
        usecase "Créer & Configurer un Projet" as UC2
        usecase "Planifier des Tâches (Gantt/Kanban)" as UC3
        usecase "Mettre à jour le statut d'une tâche" as UC4
        usecase "Consulter le Tableau de Bord" as UC5
        usecase "Déposer & Versionner un Document" as UC6
        usecase "Valider les Livrables" as UC7
    }

    Admin --> UC1
    Admin --> UC5

    PM --> UC2
    PM --> UC3
    PM --> UC5
    PM --> UC6

    Employee --> UC4
    Employee --> UC6

    Client --> UC5
    Client --> UC7
```

### Descriptions Détaillées des Cas d'Utilisation Majeurs

| Identifiant | Cas d'Utilisation : Planification des Tâches (UC3) |
| :--- | :--- |
| **Acteur Principal** | Chef de Projet |
| **Préconditions** | Le projet doit être créé et l'acteur doit être affecté comme Chef de ce projet. |
| **Scénario Nominal** | 1. Le PM accède à l'onglet "Planification" du projet.<br>2. Il sélectionne "Ajouter une tâche".<br>3. Il renseigne le titre, la description, les dates de début/fin, la priorité et les dépendances.<br>4. Il assigne la tâche à un membre de l'équipe.<br>5. Le système enregistre la tâche et notifie l'employé assigné.<br>6. Le diagramme de Gantt et le Kanban sont mis à jour en temps réel. |
| **Exceptions** | *3a. Les dates choisies dépassent la plage du projet* : Le système affiche un message d'erreur et bloque l'enregistrement.<br>*4a. Le collaborateur assigné est en surcharge* : Le système émet une alerte de surutilisation mais permet de forcer l'assignation. |

| Identifiant | Cas d'Utilisation : Dépôt et Versionnement Documentaire (UC6) |
| :--- | :--- |
| **Acteurs Principaux**| Employé, Chef de Projet |
| **Préconditions** | L'utilisateur doit avoir un droit d'écriture dans le projet concerné. |
| **Scénario Nominal** | 1. L'utilisateur clique sur "Documents" puis sur "Importer un fichier".<br>2. Il sélectionne le fichier à charger.<br>3. Le système vérifie l'absence de virus (via scanner) et la validité du format.<br>4. Si un document du même nom existe, le système propose de créer une nouvelle version (v+1).<br>5. Le fichier est chiffré en stockage objet et métadonnées enregistrées dans PostgreSQL.<br>6. L'historique d'audit enregistre l'auteur du dépôt. |
| **Exceptions** | *3a. Format interdit ou fichier infecté* : Le système rejette le dépôt et génère une alerte de sécurité. |

---

## 5. Architecture Logicielle

La plateforme s'appuie sur une structure moderne combinant l'**Architecture en Couches (Layered Architecture)** et des principes de la **Clean Architecture / Hexagonal Architecture** pour garantir l'indépendance de la logique métier vis-à-vis des frameworks et bases de données.

```
       ┌────────────────────────────────────────────────────────┐
       │                 COUCHE PRÉSENTATION                    │
       │                   (Angular UI)                         │
       └──────────────────────────┬─────────────────────────────┘
                                  │ HTTPS (REST API, JWT)
       ┌──────────────────────────▼─────────────────────────────┐
       │                COUCHE INFRASTRUCTURE                   │
       │    (Spring Boot Controllers, Security, Interceptors)   │
       └──────────────────────────┬─────────────────────────────┘
                                  │
       ┌──────────────────────────▼─────────────────────────────┐
       │                  COUCHE APPLICATION                    │
       │           (Services, DTOs, Business Rules)             │
       └──────────────────────────┬─────────────────────────────┘
                                  │
       ┌──────────────────────────▼─────────────────────────────┐
       │                     COUCHE DOMAINE                     │
       │           (Entities, Value Objects, Entities)          │
       └────────────────────────────────────────────────────────┘
```

### Choix de cette Architecture
1.  **Indépendance Vis-à-vis des Frameworks** : La logique métier centrale (Domaine) est préservée. Si l'on souhaite changer d'ORM ou de framework web, les règles métiers fondamentales restent intactes.
2.  **Séparation des Responsabilités (SoC)** : Le contrôleur gère les requêtes HTTP, le service traite la logique de flux, les entités du domaine gèrent les invariants métier, et Spring Data JPA s'occupe de l'accès aux données.
3.  **Respect des Principes SOLID** :
    *   *Single Responsibility Principle (SRP)* : Chaque classe de service ou contrôleur n'a qu'une seule raison de changer.
    *   *Open/Closed Principle (OCP)* : Les interfaces de service permettent d'étendre les comportements (par exemple, ajouter une méthode d'export sans modifier le client principal).
    *   *Liskov Substitution Principle (LSP)* : Utilisation propre du polymorphisme, notamment pour les stratégies de notifications.
    *   *Interface Segregation Principle (ISP)* : Découpage de repositories JPA spécifiques pour éviter de charger des opérations inutiles.
    *   *Dependency Inversion Principle (DIP)* : Les services dépendent d'abstractions (interfaces) de stockage plutôt que d'implémentations directes.

---

## 6. Modélisation UML Complète

### A. Diagramme de Classes (Domaine Core)

Ce diagramme présente les relations clés entre les entités principales de la plateforme :

```mermaid
classDiagram
    class User {
        +Long id
        +String email
        +String passwordHash
        +String firstName
        +String lastName
        +Role role
        +Boolean active
        +LocalDateTime createdAt
    }

    class Project {
        +Long id
        +String name
        +String description
        +LocalDate startDate
        +LocalDate endDate
        +ProjectStatus status
        +Double progressRate
        +Long managerId
    }

    class ProjectMember {
        +Long id
        +Long projectId
        +Long userId
        +MemberRole role
    }

    class Task {
        +Long id
        +String title
        +String description
        +LocalDate startDate
        +LocalDate endDate
        +TaskPriority priority
        +TaskStatus status
        +Integer estimatedHours
        +Long assigneeId
        +Long projectId
        +Long parentTaskId
    }

    class Timesheet {
        +Long id
        +Long taskId
        +Long userId
        +LocalDate date
        +Double hoursWorked
        +String description
    }

    class Document {
        +Long id
        +String name
        +String storageKey
        +String mimeType
        +Long size
        +Integer version
        +Long projectId
        +Long uploadedById
        +LocalDateTime uploadedAt
    }

    User "1" -- "*" ProjectMember : is member of
    Project "1" -- "*" ProjectMember : has
    Project "1" -- "*" Task : contains
    Project "1" -- "*" Document : has documents
    Task "1" -- "*" Timesheet : records time
    Task "1" -- "*" Task : subtasks
    User "1" -- "*" Timesheet : logs
    User "1" -- "*" Document : uploads
    User "1" -- "*" Task : is assigned to
```

### B. Diagramme de Séquence : Création d'une Tâche

Ce diagramme montre le flux d'appels lors de la création d'une tâche avec validation de la charge de l'utilisateur :

```mermaid
sequenceDiagram
    autonumber
    actor PM as Chef de Projet
    participant FE as Angular UI
    participant Gateway as Spring Security / API Gateway
    participant TaskCtrl as TaskController
    participant TaskServ as TaskService
    participant IAServ as AIService
    participant DB as PostgreSQL
    participant WebSocket as WebSocketService

    PM->>FE: Clique sur "Créer Tâche"
    FE->>Gateway: POST /api/v1/tasks (JWT Header)
    activate Gateway
    Gateway->>Gateway: Valider JWT & Rôle (PM)
    Gateway->>TaskCtrl: deleguer requete (TaskDTO)
    activate TaskCtrl
    deactivate Gateway

    TaskCtrl->>TaskServ: createTask(taskDTO)
    activate TaskServ
    
    TaskServ->>DB: Vérifier existence Projet/Assignee
    activate DB
    DB-->>TaskServ: OK (Données valides)
    deactivate DB

    TaskServ->>IAServ: analyserCharge(assigneeId, startDate, endDate)
    activate IAServ
    IAServ-->>TaskServ: Alerte Surcharge (Boolean: false)
    deactivate IAServ

    TaskServ->>DB: INSERT INTO tasks (...)
    activate DB
    DB-->>TaskServ: TaskEntity (id: 42)
    deactivate DB

    TaskServ->>WebSocket: notifyUser(assigneeId, "Nouvelle tâche assignée")
    activate WebSocket
    WebSocket-->>TaskServ: Notification envoyée
    deactivate WebSocket

    TaskServ-->>TaskCtrl: TaskDTO (id: 42)
    deactivate TaskServ

    TaskCtrl-->>FE: HTTP 201 Created (TaskDTO)
    deactivate TaskCtrl
    FE-->>PM: Affiche la tâche sur le Kanban
```

### C. Diagramme d'Activités : Cycle de Vie d'une Tâche

```mermaid
stateDiagram-v2
    [*] --> A_Faire : Création de la tâche
    A_Faire --> En_Cours : Assignation & Démarrage
    En_Cours --> En_Revue : Soumission pour validation
    
    state En_Revue <<choice>>
    En_Revue --> Approuve : Par le Chef de projet
    En_Revue --> A_Faire : Rejeté (Corrections requises)
    
    Approuve --> Termine
    Termine --> [*]
```

### D. Diagramme de Composants (Architecture Physique/Logique)

```mermaid
graph LR
    subgraph ClientBrowser [Navigateur Client]
        Angular[Angular Web App]
        RxJS[RxJS / State Management]
    end

    subgraph API_Gateway [Reverse Proxy & Security]
        Nginx[Nginx / Gateway]
    end

    subgraph App_Server [Backend Spring Boot]
        SecModule[Security & JWT Controller]
        TaskModule[Task & Project Services]
        DocModule[Document Management Service]
        AIModule[AI Analytic Engine]
    end

    subgraph Data_Storage [Persistance & Caching]
        Postgres[(PostgreSQL DB)]
        Redis[(Redis Cache)]
        S3[(AWS S3 / Storage Objet)]
    end

    Angular -->|HTTPS / WSS| Nginx
    Nginx -->|Route & Load Balance| SecModule
    SecModule --> TaskModule
    SecModule --> DocModule
    TaskModule --> Postgres
    TaskModule --> Redis
    DocModule --> S3
    TaskModule --> AIModule
```

### E. Diagramme de Déploiement (Production cible sur Kubernetes)

```mermaid
graph TD
    UserDev[Utilisateur] -->|DNS / HTTPS| Ingress[Kubernetes Ingress Controller]
    
    subgraph K8s_Cluster [Cluster Kubernetes]
        Ingress -->|Route / Port 80-443| FE_Pod[Pod Frontend - Nginx + Angular]
        Ingress -->|Route /api/*| BE_Pod_1[Pod Backend - Spring Boot Instance 1]
        Ingress -->|Route /api/*| BE_Pod_2[Pod Backend - Spring Boot Instance 2]
        
        subgraph Databases [Storage Tier]
            PG_Master[(PostgreSQL Primary)]
            PG_Replica[(PostgreSQL Read Replica)]
            Redis_Cluster[(Redis Cluster - Cache/Session)]
        end
    end
    
    subgraph External_Cloud [Services Cloud Externes]
        S3_Bucket[(S3 Object Storage - Documents)]
        OpenAI[API LLM Externe / Python IA Service]
    end
    
    BE_Pod_1 --> PG_Master
    BE_Pod_2 --> PG_Master
    PG_Master -->|Réplication Synchrone| PG_Replica
    BE_Pod_1 -.-> PG_Replica
    BE_Pod_2 -.-> PG_Replica
    
    BE_Pod_1 --> Redis_Cluster
    BE_Pod_2 --> Redis_Cluster
    BE_Pod_1 --> S3_Bucket
    BE_Pod_1 --> OpenAI
```
