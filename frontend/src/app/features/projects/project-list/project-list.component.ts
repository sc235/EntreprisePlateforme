import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router, RouterModule } from '@angular/router';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { ProjectService } from '../../../core/services/project.service';
import { AuthService } from '../../../core/services/auth.service';
import { Project, ProjectStatus } from '../../../core/models/project.model';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-project-list',
  standalone: true,
  imports: [
    CommonModule,
    RouterModule,
    ReactiveFormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatProgressBarModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSnackBarModule
  ],
  templateUrl: './project-list.component.html',
  styleUrls: ['./project-list.component.css']
})
export class ProjectListComponent implements OnInit {
  private projectService = inject(ProjectService);
  private authService = inject(AuthService);
  private fb = inject(FormBuilder);
  private snackBar = inject(MatSnackBar);
  private router = inject(Router);

  projects = signal<Project[]>([]);
  filteredProjects = signal<Project[]>([]);
  isLoading = signal<boolean>(false);
  
  // Status filter selected
  statusFilter = signal<string>('ALL');

  // Project creation form variables
  showCreateForm = signal<boolean>(false);
  projectForm!: FormGroup;

  // Check roles
  get canCreate(): boolean {
    const role = this.authService.currentUserSignal()?.role;
    return role === Role.ADMIN || role === Role.DIRECTOR || role === Role.PROJECT_MANAGER;
  }

  ngOnInit(): void {
    this.loadProjects();
    this.initForm();
  }

  loadProjects(): void {
    this.isLoading.set(true);
    this.projectService.getProjects().subscribe({
      next: (data) => {
        this.projects.set(data);
        this.applyFilter();
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.snackBar.open('Erreur lors du chargement des projets', 'Fermer', { duration: 5000 });
      }
    });
  }

  initForm(): void {
    this.projectForm = this.fb.group({
      name: ['', [Validators.required, Validators.minLength(3)]],
      description: [''],
      startDate: ['', [Validators.required]],
      endDate: ['', [Validators.required]]
    });
  }

  setFilter(status: string): void {
    this.statusFilter.set(status);
    this.applyFilter();
  }

  applyFilter(): void {
    const all = this.projects();
    const filter = this.statusFilter();
    
    if (filter === 'ALL') {
      this.filteredProjects.set(all);
    } else {
      this.filteredProjects.set(all.filter(p => p.status === filter));
    }
  }

  toggleCreateForm(): void {
    this.showCreateForm.set(!this.showCreateForm());
    if (!this.showCreateForm()) {
      this.projectForm.reset();
    }
  }

  onSubmit(): void {
    if (this.projectForm.invalid) return;

    this.isLoading.set(true);
    const formValue = this.projectForm.value;
    
    // Auto-associate creator as manager
    const managerId = undefined; // backend handles defaults or mappings

    this.projectService.createProject(formValue).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Projet créé avec succès !', 'Fermer', { duration: 3000 });
        this.toggleCreateForm();
        this.loadProjects();
      },
      error: (err) => {
        this.isLoading.set(false);
        const msg = err.error?.message || 'Erreur lors de la création du projet';
        this.snackBar.open(msg, 'Fermer', { duration: 5000 });
      }
    });
  }

  viewDetails(id: number): void {
    this.router.navigate(['/projects', id]);
  }
}
