# Conception de la Base de Données - PostgreSQL

Ce document détaille la modélisation de la base de données PostgreSQL de la plateforme, incluant le Modèle Conceptuel (MCD), le Modèle Logique (MLD), les structures relationnelles et le script DDL (Data Definition Language) de production.

---

## 1. Modèle Conceptuel de Données (MCD)

Le MCD est structuré autour des entités métier fondamentales de la gestion de projet et de la collaboration :

### Entités et Attributs
1.  **Utilisateur (User)** : Identifiant unique, Email (unique), Hash du mot de passe, Prénom, Nom, Rôle global, Statut actif/inactif, Timestamps.
2.  **Projet (Project)** : Identifiant unique, Nom du projet, Description, Date de début, Date de fin, Statut du projet (Planifié, En Cours, Bloqué, Terminé, Archivé), Taux de progression (%), Identifiant du Chef de Projet (relation avec Utilisateur).
3.  **Membre de Projet (ProjectMember)** : Table d'association associant un Utilisateur à un Projet avec un rôle spécifique au sein de ce projet (ex. Développeur, Validateur, Observateur).
4.  **Tâche (Task)** : Identifiant unique, Titre, Description, Date de début, Date d'échéance, Priorité (Faible, Moyenne, Haute, Critique), Statut (À faire, En cours, En revue, Terminé), Heures estimées, Heures réelles consommées.
5.  **Dépendance de Tâche (TaskDependency)** : Lien d'antériorité associant une tâche à une autre (la tâche A doit être finie avant le début de la tâche B).
6.  **Feuille de Temps (Timesheet)** : Identifiant unique, Date de saisie, Nombre d'heures travaillées, Description textuelle du travail accompli.
7.  **Document (Document)** : Identifiant unique, Nom, Clé de stockage objet (S3), Type MIME, Taille, Version actuelle, Timestamps.
8.  **Version de Document (DocumentVersion)** : Historique des versions successives des fichiers pour assurer la traçabilité.
9.  **Journal d'Audit (AuditLog)** : Historique immuable des actions utilisateur (création, modification, suppression) pour la sécurité et la conformité.
10. **Notification** : Messages ou alertes envoyés aux utilisateurs avec un statut de lecture.

---

## 2. Modèle Logique de Données (MLD)

Les relations logiques sont définies ci-dessous avec leurs clés primaires (PK) et clés étrangères (FK) :

*   **USERS** (<ins>user_id</ins>, email, password_hash, first_name, last_name, role, active, created_at, updated_at)
*   **PROJECTS** (<ins>project_id</ins>, name, description, start_date, end_date, status, progress_rate, manager_id#, created_at, updated_at)
    *   *FK manager_id* référence `USERS(user_id)`
*   **PROJECT_MEMBERS** (<ins>member_id</ins>, project_id#, user_id#, project_role, joined_at)
    *   *FK project_id* référence `PROJECTS(project_id)` ON DELETE CASCADE
    *   *FK user_id* référence `USERS(user_id)` ON DELETE CASCADE
*   **TASKS** (<ins>task_id</ins>, title, description, start_date, end_date, priority, status, estimated_hours, actual_hours, project_id#, assignee_id#, parent_task_id#, created_at, updated_at)
    *   *FK project_id* référence `PROJECTS(project_id)` ON DELETE CASCADE
    *   *FK assignee_id* référence `USERS(user_id)` ON DELETE SET NULL
    *   *FK parent_task_id* référence `TASKS(task_id)` ON DELETE CASCADE
*   **TASK_DEPENDENCIES** (<ins>dependency_id</ins>, task_id#, depends_on_task_id#, dependency_type)
    *   *FK task_id* référence `TASKS(task_id)` ON DELETE CASCADE
    *   *FK depends_on_task_id* référence `TASKS(task_id)` ON DELETE CASCADE
*   **TIMESHEETS** (<ins>timesheet_id</ins>, task_id#, user_id#, date, hours_worked, description, created_at)
    *   *FK task_id* référence `TASKS(task_id)` ON DELETE CASCADE
    *   *FK user_id* référence `USERS(user_id)` ON DELETE CASCADE
*   **DOCUMENTS** (<ins>document_id</ins>, name, current_storage_key, current_version, project_id#, uploaded_by_id#, created_at, updated_at)
    *   *FK project_id* référence `PROJECTS(project_id)` ON DELETE CASCADE
    *   *FK uploaded_by_id* référence `USERS(user_id)` ON DELETE SET NULL
*   **DOCUMENT_VERSIONS** (<ins>version_id</ins>, document_id#, version_number, storage_key, size, uploaded_by_id#, uploaded_at)
    *   *FK document_id* référence `DOCUMENTS(document_id)` ON DELETE CASCADE
    *   *FK uploaded_by_id* référence `USERS(user_id)` ON DELETE SET NULL
*   **AUDIT_LOGS** (<ins>log_id</ins>, user_id#, action, entity_name, entity_id, old_values, new_values, ip_address, created_at)
    *   *FK user_id* référence `USERS(user_id)` ON DELETE SET NULL
*   **NOTIFICATIONS** (<ins>notification_id</ins>, user_id#, title, message, is_read, type, created_at)
    *   *FK user_id* référence `USERS(user_id)` ON DELETE CASCADE

---

## 3. Schéma Relationnel & DDL de Production (SQL)

Le script SQL suivant crée les tables dans PostgreSQL en appliquant les types de données optimaux, les contraintes de clés, et les index de performance.

```sql
-- Création des types énumérés spécifiques
CREATE TYPE user_role AS ENUM ('ADMIN', 'DIRECTOR', 'PROJECT_MANAGER', 'EMPLOYEE', 'CLIENT');
CREATE TYPE project_status AS ENUM ('PLANNED', 'IN_PROGRESS', 'ON_HOLD', 'COMPLETED', 'ARCHIVED');
CREATE TYPE task_priority AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL');
CREATE TYPE task_status AS ENUM ('TODO', 'IN_PROGRESS', 'IN_REVIEW', 'DONE');
CREATE TYPE project_member_role AS ENUM ('LEAD', 'DEVELOPER', 'QA', 'VIEWER');
CREATE TYPE dependency_type AS ENUM ('FINISH_TO_START', 'START_TO_START', 'FINISH_TO_FINISH');

-- ==========================================
-- 1. Table des Utilisateurs (USERS)
-- ==========================================
CREATE TABLE users (
    user_id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role user_role NOT NULL DEFAULT 'EMPLOYEE',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Index pour recherche rapide par email
CREATE INDEX idx_users_email ON users(email);

-- ==========================================
-- 2. Table des Projets (PROJECTS)
-- ==========================================
CREATE TABLE projects (
    project_id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status project_status NOT NULL DEFAULT 'PLANNED',
    progress_rate NUMERIC(5, 2) NOT NULL DEFAULT 0.00 CHECK (progress_rate >= 0.00 AND progress_rate <= 100.00),
    manager_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_project_dates CHECK (end_date >= start_date)
);

CREATE INDEX idx_projects_manager ON projects(manager_id);
CREATE INDEX idx_projects_status ON projects(status);

-- ==========================================
-- 3. Table des Membres de Projet (PROJECT_MEMBERS)
-- ==========================================
CREATE TABLE project_members (
    member_id BIGSERIAL PRIMARY KEY,
    project_id BIGINT NOT NULL REFERENCES projects(project_id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    project_role project_member_role NOT NULL DEFAULT 'DEVELOPER',
    joined_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_project_user UNIQUE (project_id, user_id)
);

CREATE INDEX idx_members_project ON project_members(project_id);
CREATE INDEX idx_members_user ON project_members(user_id);

-- ==========================================
-- 4. Table des Tâches (TASKS)
-- ==========================================
CREATE TABLE tasks (
    task_id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    priority task_priority NOT NULL DEFAULT 'MEDIUM',
    status task_status NOT NULL DEFAULT 'TODO',
    estimated_hours INTEGER NOT NULL DEFAULT 0 CHECK (estimated_hours >= 0),
    actual_hours NUMERIC(6, 2) NOT NULL DEFAULT 0.00 CHECK (actual_hours >= 0),
    project_id BIGINT NOT NULL REFERENCES projects(project_id) ON DELETE CASCADE,
    assignee_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    parent_task_id BIGINT REFERENCES tasks(task_id) ON DELETE CASCADE,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_task_dates CHECK (end_date >= start_date)
);

CREATE INDEX idx_tasks_project ON tasks(project_id);
CREATE INDEX idx_tasks_assignee ON tasks(assignee_id);
CREATE INDEX idx_tasks_status ON tasks(status);
CREATE INDEX idx_tasks_parent ON tasks(parent_task_id);

-- ==========================================
-- 5. Table des Dépendances de Tâches
-- ==========================================
CREATE TABLE task_dependencies (
    dependency_id BIGSERIAL PRIMARY KEY,
    task_id BIGINT NOT NULL REFERENCES tasks(task_id) ON DELETE CASCADE,
    depends_on_task_id BIGINT NOT NULL REFERENCES tasks(task_id) ON DELETE CASCADE,
    type dependency_type NOT NULL DEFAULT 'FINISH_TO_START',
    CONSTRAINT uq_task_dependency UNIQUE (task_id, depends_on_task_id),
    CONSTRAINT chk_self_dependency CHECK (task_id <> depends_on_task_id)
);

-- ==========================================
-- 6. Table des Feuilles de Temps (TIMESHEETS)
-- ==========================================
CREATE TABLE timesheets (
    timesheet_id BIGSERIAL PRIMARY KEY,
    task_id BIGINT NOT NULL REFERENCES tasks(task_id) ON DELETE CASCADE,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    date DATE NOT NULL,
    hours_worked NUMERIC(4, 2) NOT NULL CHECK (hours_worked > 0.00 AND hours_worked <= 24.00),
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_timesheets_task ON timesheets(task_id);
CREATE INDEX idx_timesheets_user ON timesheets(user_id);
CREATE INDEX idx_timesheets_date ON timesheets(date);

-- ==========================================
-- 7. Table des Documents (DOCUMENTS)
-- ==========================================
CREATE TABLE documents (
    document_id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    current_storage_key VARCHAR(512) NOT NULL,
    current_version INTEGER NOT NULL DEFAULT 1,
    project_id BIGINT NOT NULL REFERENCES projects(project_id) ON DELETE CASCADE,
    uploaded_by_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_documents_project ON documents(project_id);

-- ==========================================
-- 8. Table des Versions de Documents
-- ==========================================
CREATE TABLE document_versions (
    version_id BIGSERIAL PRIMARY KEY,
    document_id BIGINT NOT NULL REFERENCES documents(document_id) ON DELETE CASCADE,
    version_number INTEGER NOT NULL,
    storage_key VARCHAR(512) NOT NULL,
    size BIGINT NOT NULL, -- en octets
    uploaded_by_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    uploaded_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_doc_versions_doc ON document_versions(document_id);

-- ==========================================
-- 9. Table des Journaux d'Audit (AUDIT_LOGS)
-- ==========================================
CREATE TABLE audit_logs (
    log_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(user_id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    entity_name VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    old_values JSONB,
    new_values JSONB,
    ip_address VARCHAR(45),
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Index GIN sur les colonnes JSONB pour des requêtes d'audit rapides
CREATE INDEX idx_audit_logs_new_values ON audit_logs USING gin (new_values);
CREATE INDEX idx_audit_logs_action ON audit_logs(action);

-- ==========================================
-- 10. Table des Notifications
-- ==========================================
CREATE TABLE notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(user_id) ON DELETE CASCADE,
    title VARCHAR(150) NOT NULL,
    message TEXT NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    type VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_notifications_user_unread ON notifications(user_id) WHERE is_read = FALSE;

-- ==========================================
-- Triggers PostgreSQL pour auto-update updated_at
-- ==========================================
CREATE OR REPLACE FUNCTION update_modified_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_users_modtime BEFORE UPDATE ON users FOR EACH ROW EXECUTE PROCEDURE update_modified_column();
CREATE TRIGGER update_projects_modtime BEFORE UPDATE ON projects FOR EACH ROW EXECUTE PROCEDURE update_modified_column();
CREATE TRIGGER update_tasks_modtime BEFORE UPDATE ON tasks FOR EACH ROW EXECUTE PROCEDURE update_modified_column();
CREATE TRIGGER update_documents_modtime BEFORE UPDATE ON documents FOR EACH ROW EXECUTE PROCEDURE update_modified_column();
```

---

## 4. Stratégie d'Optimisation de Performance Base de Données

1.  **Indexation Ciblée** :
    *   Indexation systématique de toutes les clés étrangères (FK) pour éviter des *Table Scans* coûteux lors des jointures (`JOIN`).
    *   Index conditionnel (partiel) pour les notifications non lues (`WHERE is_read = FALSE`) afin d'accélérer les lectures au chargement de l'interface utilisateur.
    *   Index GIN sur la colonne JSONB `new_values` dans `audit_logs` pour permettre des recherches transversales complexes sans dégrader les performances.
2.  **Partitionnement des tables (Sharding Logique)** :
    *   Pour les grandes entreprises, la table `audit_logs` ou `timesheets` peut grandir de manière critique. Nous prévoyons un partitionnement par plage de dates (`PARTITION BY RANGE (created_at)`) par trimestre ou par année pour faciliter les purges et les archivages.
3.  **Contraintes d'Intégrité Strictes** :
    *   `CHECK` pour empêcher les dates de fin d'être inférieures aux dates de début.
    *   `CHECK` sur les heures de feuilles de temps pour s'assurer que les valeurs saisies sont plausibles (ex. supérieures à 0h et inférieures ou égales à 24h par jour).
    *   Contrainte d'unicité composite sur la table d'association `project_members` pour éviter d'inscrire deux fois un collaborateur sur le même projet.
