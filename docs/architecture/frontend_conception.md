# Conception Frontend (Angular / TypeScript)

Ce document détaille l'architecture client développée avec **Angular 17+**, en exploitant les composants autonomes (*Standalone Components*), les **Signals** pour la réactivité de l'état, et **Angular Material** pour l'interface utilisateur.

---

## 1. Structure du Projet Frontend

Pour maintenir le projet ordonné et extensible, la structure suivante est adoptée :

```
src/app/
├── core/                       # singletons globaux (services transverses, guards, interceptors)
│   ├── guards/                 # auth.guard.ts, role.guard.ts
│   ├── interceptors/           # jwt.interceptor.ts, error.interceptor.ts
│   └── services/               # auth.service.ts, theme.service.ts
├── shared/                     # composants, directives et pipes partagés
│   ├── components/             # button, card, loading-spinner
│   └── material.module.ts      # importations consolidées de Angular Material
├── features/                   # modules de fonctionnalités (lazy-loaded)
│   ├── auth/                   # login, forgot-password
│   ├── dashboard/              # kpi-widgets, productivity-charts
│   ├── projects/               # project-list, project-detail, project-form
│   └── tasks/                  # kanban-board, gantt-view, task-detail
└── app.routes.ts               # routage central de l'application
```

---

## 2. Routage et Guards (Lazy Loading)

Le fichier de routage principal configure le chargement à la demande (*Lazy Loading*) pour optimiser le temps de chargement initial de l'application :

```typescript
// src/app/app.routes.ts
import { Routes } from '@angular/router';
import { AuthGuard } from './core/guards/auth.guard';
import { RoleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  { 
    path: 'login', 
    loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent) 
  },
  {
    path: 'dashboard',
    loadComponent: () => import('./features/dashboard/dashboard.component').then(m => m.DashboardComponent),
    canActivate: [AuthGuard]
  },
  {
    path: 'projects',
    loadComponent: () => import('./features/projects/project-list/project-list.component').then(m => m.ProjectListComponent),
    canActivate: [AuthGuard]
  },
  {
    path: 'admin',
    loadComponent: () => import('./features/admin/admin.component').then(m => m.AdminComponent),
    canActivate: [AuthGuard, RoleGuard],
    data: { expectedRoles: ['ADMIN'] }
  },
  { path: '', redirectTo: '/dashboard', pathMatch: 'full' },
  { path: '**', redirectTo: '/dashboard' }
];
```

---

## 3. Intercepteur HTTP (Gestion JWT & Rafraîchissement Auto)

L'intercepteur injecte automatiquement le jeton JWT dans les en-têtes de chaque requête HTTP sortante et intercepte les erreurs 401 pour rafraîchir le jeton sans perturber l'expérience utilisateur.

```typescript
// src/app/core/interceptors/jwt.interceptor.ts
import { HttpInterceptorFn, HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';
import { catchError, switchMap, throwError } from 'rxjs';

export const jwtInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const token = authService.getAccessToken();

  let clonedReq = req;
  if (token) {
    clonedReq = req.clone({
      setHeaders: { Authorization: `Bearer ${token}` }
    });
  }

  return next(clonedReq).pipe(
    catchError((error) => {
      if (error instanceof HttpErrorResponse && error.status === 401) {
        // Tentative de rafraîchissement du Token
        return authService.refreshToken().pipe(
          switchMap((newTokenResponse) => {
            const newRequest = req.clone({
              setHeaders: { Authorization: `Bearer ${newTokenResponse.accessToken}` }
            });
            return next(newRequest);
          }),
          catchError((err) => {
            authService.logout(); // Si le refresh échoue, déconnexion forcée
            return throwError(() => err);
          })
        );
      }
      return throwError(() => error);
    })
  );
};
```

---

## 4. Gestion d'État (RxJS & Angular Signals)

Nous marions l'usage de **RxJS** (pour les flux de données complexes, les WebSockets et les appels HTTP) et des **Signals** d'Angular (pour la mise à jour fine et ultra-performante du DOM).

```typescript
// Exemple de service gérant l'état des projets avec des Signals
import { Injectable, signal, computed, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Project } from '../../shared/models/project.model';

@Injectable({ providedIn: 'root' })
export class ProjectStateService {
  private http = inject(HttpClient);
  
  // State Signals
  projects = signal<Project[]>([]);
  loading = signal<boolean>(false);
  filter = signal<string>('ALL');

  // Computed Properties (Read-Only)
  filteredProjects = computed(() => {
    const allProjects = this.projects();
    const currentFilter = this.filter();
    if (currentFilter === 'ALL') return allProjects;
    return allProjects.filter(p => p.status === currentFilter);
  });

  loadProjects() {
    this.loading.set(true);
    this.http.get<Project[]>('/api/v1/projects').subscribe({
      next: (data) => {
        this.projects.set(data);
        this.loading.set(false);
      },
      error: () => this.loading.set(false)
    });
  }
}
```

---

## 5. Formulaires Réactifs et Validation Globale

Pour assurer la qualité des données saisies côté client, les formulaires exploitent `ReactiveFormsModule` d'Angular avec retour d'information visuel immédiat basé sur Angular Material.

```typescript
// Exemple de validation réactive dans le composant de création de projet
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'app-project-form',
  standalone: true,
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  templateUrl: './project-form.component.html'
})
export class ProjectFormComponent implements OnInit {
  private fb = inject(FormBuilder);
  projectForm!: FormGroup;

  ngOnInit() {
    this.projectForm = this.fb.group({
      name: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(100)]],
      description: ['', [Validators.maxLength(500)]],
      startDate: ['', [Validators.required]],
      endDate: ['', [Validators.required]]
    }, { validators: this.dateLessThan('startDate', 'endDate') });
  }

  // Validateur personnalisé pour la cohérence des dates
  private dateLessThan(from: string, to: string) {
    return (group: FormGroup): {[key: string]: any} | null => {
      const f = group.controls[from].value;
      const t = group.controls[to].value;
      if (f && t && new Date(f) > new Date(t)) {
        return { datesInconsistent: true };
      }
      return null;
    };
  }

  onSubmit() {
    if (this.projectForm.valid) {
      console.log('Données du projet valides : ', this.projectForm.value);
    }
  }
}
```

---

## 6. Structure du Tableau de Bord (KPIs Métiers)

L'interface du tableau de bord est organisée selon un découpage modulaire sous forme de cartes d'indicateurs (Widgets) et de graphiques interactifs (via Chart.js ou ngx-charts) :

1.  **Cartes KPI Synthétiques (Haut de page)** :
    *   *Projets Actifs* (Nombre de projets au statut `IN_PROGRESS`).
    *   *Projets en Retard* (Nombre de projets non clos dont la date de fin est dépassée).
    *   *Heures Consommées vs Estimées* (Taux de consommation du budget temps).
    *   *Taux Moyen d'Avancement* (Progression moyenne globale calculée sur les tâches).
2.  **Graphiques Visuels (Corps du Dashboard)** :
    *   *Charge des Employés* (Diagramme en barres empilées montrant les heures allouées par semaine pour chaque membre de l'équipe).
    *   *Productivité / Vitesse de Livraison* (Nombre de tâches complétées par semaine comparé aux tâches créées).
    *   *Temps Moyen de Résolution* (Durée moyenne entre le passage d'une tâche à `IN_PROGRESS` et son passage à `DONE`).
