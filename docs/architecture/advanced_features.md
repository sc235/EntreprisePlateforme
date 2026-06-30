# Fonctionnalités Avancées & Modules d'Intelligence Artificielle

Ce document présente l'architecture technique des fonctionnalités avancées et les modules d'Intelligence Artificielle intégrés à la plateforme de gestion de projet.

---

## 1. Vues Interactives (Kanban, Gantt et Calendrier)

Ces trois vues sont synchronisées avec le même modèle d'état en arrière-plan. Toute action utilisateur déclenche une mise à jour d'API et se propage instantanément :

```
                  ┌───────────────────────────────┐
                  │      Projets & Tâches (State) │
                  └──────┬───────┬─────────┬──────┘
                         │       │         │
        ┌────────────────▼──┐  ┌─▼─────────▼──────┐  ┌───▼───────────────┐
        │   Kanban (Drag/Drop)│  │   Gantt Diagram  │  │   Calendrier      │
        │   Statut & Priorité │  │   Jalons & Liens │  │   Échéances (Day) │
        └───────────────────┬─┘  └─────────┬──────┘  └───────┬───────────┘
                            │              │                 │
                            └──────────────┼─────────────────┘
                                           │ API call
                                   ┌───────▼───────┐
                                   │ PostgreSQL DB │
                                   └───────────────┘
```

*   **Tableau Kanban** : Permet le changement de statut par glisser-déposer (*drag-and-drop* via `@angular/cdk/drag-drop`).
*   **Diagramme de Gantt** : Représente visuellement le planning et les liens de dépendances entre tâches (implémenté via des bibliothèques de rendu SVG performantes comme dhtmlxGantt ou D3.js). Les modifications de durée par étirement de barre mettent à jour les dates de début et fin de la tâche.
*   **Calendrier** : Vue mensuelle/hebdomadaire compilant les dates limites de livrables et les réunions de projet (implémenté via FullCalendar Angular).

---

## 2. Temps Réel et Collaboration (WebSockets)

Pour éviter que les utilisateurs ne travaillent sur des données obsolètes, l'application intègre le protocole **WebSocket** avec **STOMP (Simple Text Orientated Messaging Protocol)** au-dessus de Spring Boot WebSocket Message Broker.

### Cas d'usages gérés en temps réel
1.  **Notifications de modification de tâches** : Si un collaborateur change le statut d'une tâche, le Kanban des autres membres du projet se met à jour sans rafraîchir la page.
2.  **Messagerie instantanée (Chat)** : Canaux de discussion par projet et messagerie directe.
3.  **Présence des utilisateurs** : Indicateur visuel "En ligne / Hors ligne / En cours de saisie" sur l'interface.

### Configuration du Message Broker (Spring Boot)

```java
package com.enterprise.pm.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Active un broker en mémoire pour envoyer les messages aux clients
        // /topic pour le broadcast général, /queue pour les messages ciblés
        config.enableSimpleBroker("/topic", "/queue");
        
        // Préfixe pour les messages envoyés depuis le client vers les @MessageMapping du Backend
        config.setApplicationDestinationPrefixes("/app");
        
        // Préfixe pour les messages destinés à un utilisateur spécifique (Spring Security integration)
        config.setUserDestinationPrefix("/user");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Point d'entrée de connexion WebSocket pour le client Angular
        registry.addEndpoint("/ws-connect")
                .setAllowedOrigins("http://localhost:4200")
                .withSockJS(); // Fallback si WebSocket n'est pas supporté
    }
}
```

---

## 3. Gestion Documentaire (GED), Audit et Versioning

La plateforme héberge les livrables d'entreprise de manière sécurisée :

*   **Stockage Physique** : AWS S3 ou compatible (MinIO pour le développement local). Les fichiers ne sont jamais stockés dans la base de données. Seuls les chemins (*storage key*) et les métadonnées y sont conservés.
*   **Versionnage de Fichiers** : Lorsqu'un fichier portant le même nom est chargé dans un projet, un nouvel enregistrement est ajouté à la table `document_versions` avec un `version_number` incrémenté. L'utilisateur peut ainsi restaurer d'anciennes versions à tout moment.
*   **Structure d'archivage S3** :
    `s3://company-bucket/tenants/{tenant_id}/projects/{project_id}/documents/{document_id}/v{version}/{filename}`
*   **Piste d'Audit Interne** : Toute action critique (téléchargement, suppression, accès interdit) génère une ligne asynchrone dans `audit_logs` via un aspect AOP (`@Around` Spring AOP) ou un Intercepteur de requêtes.

---

## 4. Modules d'Intelligence Artificielle (IA)

La plateforme se différencie par l'intégration d'un microservice d'intelligence artificielle (Python FastAPI + LangChain / PyTorch) ou via l'appel d'APIs de LLM sécurisés.

### Module 1 : Prédiction des retards (Analytics prédictif)
*   *Fonctionnement* : Un algorithme de forêt d'arbres décisionnels (*Random Forest*) ou de régression linéaire analyse l'historique d'un projet : vitesse de complétion des tâches de l'assigné, complexité estimée et dépendances critiques.
*   *Restitution* : Calcul d'un "score de risque de retard" (0 à 100%) sur chaque tâche. Si la date estimée de fin de la tâche dépasse la date d'échéance contractuelle du projet, une alerte visuelle orange/rouge est affichée sur le Gantt du PM.

### Module 2 : Estimation automatique des durées de tâches
*   *Fonctionnement* : Traitement automatique du langage naturel (NLP) sur le titre et la description saisis pour la tâche.
*   *Restitution* : L'IA compare la description à une base historique de 10 000 tâches déjà complétées et propose une estimation suggérée en heures : *"L'IA suggère 24 heures pour cette tâche de type Intégration API"*.

### Module 3 : Résumé automatique de l'avancement (LLM Generatif)
*   *Fonctionnement* : Une tâche cron hebdomadaire extrait les données opérationnelles (tâches finies, bloquées, rapports de temps, commentaires récents). Ces données sont structurées dans un prompt sécurisé envoyé à un LLM.
*   *Restitution* : Génération d'un rapport de synthèse de 3 paragraphes pour le Directeur, listant les faits marquants, les blocages critiques et les plans pour la semaine suivante.

### Module 4 : Assistant Conversationnel Projet (Chatbot Copilot)
*   *Fonctionnement* : Intégration d'un agent RAG (Retrieval-Augmented Generation) connecté à la base documentaire et à la base de données de tâches du projet de l'utilisateur.
*   *Restitution* : Interface de chat accessible au Chef de projet et au Client. Exemple de question : *"Quelles sont les tâches en attente de validation par le client et y a-t-il des blocages signalés par Paul cette semaine ?"*.

### Module 5 : Recommandation intelligente d'affectation
*   *Fonctionnement* : Analyse des compétences déclarées des collaborateurs (issues de leur profil) combinée avec l'historique de leurs tâches terminées avec succès.
*   *Restitution* : Lors de la création d'une tâche, le système propose le top 3 des profils les plus qualifiés et disponibles : *"Recommandation : Sophie L. (95% de pertinence, disponibilité : 15h cette semaine)"*.
