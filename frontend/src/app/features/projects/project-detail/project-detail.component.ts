import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterModule } from '@angular/router';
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
import { TaskBoardComponent } from '../task-board/task-board.component';
import { ProjectDocumentsComponent } from '../project-documents/project-documents.component';
import { Project, ProjectMember, ProjectMemberRole } from '../../../core/models/project.model';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-project-detail',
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
    MatSnackBarModule,
    TaskBoardComponent,
    ProjectDocumentsComponent
  ],
  templateUrl: './project-detail.component.html',
  styleUrls: ['./project-detail.component.css']
})
export class ProjectDetailComponent implements OnInit {
  private route = inject(ActivatedRoute);
  private projectService = inject(ProjectService);
  private authService = inject(AuthService);
  private fb = inject(FormBuilder);
  private snackBar = inject(MatSnackBar);

  projectId!: number;
  project = signal<Project | null>(null);
  members = signal<ProjectMember[]>([]);
  isLoading = signal<boolean>(false);

  // Member form variables
  showMemberForm = signal<boolean>(false);
  memberForm!: FormGroup;
  rolesList = Object.values(ProjectMemberRole);

  get isManagerOrAdmin(): boolean {
    const user = this.authService.currentUserSignal();
    if (!user) return false;
    if (user.role === Role.ADMIN || user.role === Role.DIRECTOR) return true;
    return this.project()?.managerEmail === user.email;
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.projectId = +idParam;
      this.loadProjectDetails();
      this.initForm();
    }
  }

  initForm(): void {
    this.memberForm = this.fb.group({
      userId: ['', [Validators.required, Validators.pattern(/^[0-9]+$/)]],
      role: [ProjectMemberRole.DEVELOPER, [Validators.required]]
    });
  }

  loadProjectDetails(): void {
    this.isLoading.set(true);
    
    // Fetch project
    this.projectService.getProjectById(this.projectId).subscribe({
      next: (projectData) => {
        this.project.set(projectData);
        // Fetch members
        this.projectService.getProjectMembers(this.projectId).subscribe({
          next: (membersData) => {
            this.members.set(membersData);
            this.isLoading.set(false);
          },
          error: () => this.isLoading.set(false)
        });
      },
      error: () => {
        this.isLoading.set(false);
        this.snackBar.open('Erreur lors du chargement des détails du projet', 'Fermer', { duration: 5000 });
      }
    });
  }

  toggleMemberForm(): void {
    this.showMemberForm.set(!this.showMemberForm());
    if (!this.showMemberForm()) {
      this.memberForm.reset({ role: ProjectMemberRole.DEVELOPER });
    }
  }

  onAddMember(): void {
    if (this.memberForm.invalid) return;

    this.isLoading.set(true);
    const { userId, role } = this.memberForm.value;

    this.projectService.addProjectMember(this.projectId, { userId: +userId, role }).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Collaborateur ajouté avec succès !', 'Fermer', { duration: 3000 });
        this.toggleMemberForm();
        this.loadProjectDetails(); // Reload members list
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || "Erreur lors de l'ajout du membre";
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }
}
