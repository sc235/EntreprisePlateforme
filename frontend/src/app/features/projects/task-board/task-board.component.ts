import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { TaskService } from '../../../core/services/task.service';
import { TimesheetService } from '../../../core/services/timesheet.service';
import { ProjectService } from '../../../core/services/project.service';
import { AuthService } from '../../../core/services/auth.service';
import { Task, TaskStatus, TaskPriority } from '../../../core/models/task.model';
import { ProjectMember } from '../../../core/models/project.model';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-task-board',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatSnackBarModule
  ],
  templateUrl: './task-board.component.html',
  styleUrls: ['./task-board.component.css']
})
export class TaskBoardComponent implements OnInit {
  private taskService = inject(TaskService);
  private timesheetService = inject(TimesheetService);
  private projectService = inject(ProjectService);
  private authService = inject(AuthService);
  private fb = inject(FormBuilder);
  private snackBar = inject(MatSnackBar);

  @Input({ required: true }) projectId!: number;
  
  // Lists
  tasks = signal<Task[]>([]);
  projectMembers = signal<ProjectMember[]>([]);
  isLoading = signal<boolean>(false);

  // Kanban Columns
  todoTasks = signal<Task[]>([]);
  inProgressTasks = signal<Task[]>([]);
  inReviewTasks = signal<Task[]>([]);
  doneTasks = signal<Task[]>([]);

  // Task creation/edition modal variables
  showTaskForm = signal<boolean>(false);
  taskForm!: FormGroup;
  priorities = Object.values(TaskPriority);
  statuses = Object.values(TaskStatus);
  editingTaskId = signal<number | null>(null);

  // Timesheet modal variables
  showTimesheetForm = signal<boolean>(false);
  selectedTask = signal<Task | null>(null);
  timesheetForm!: FormGroup;

  get isManagerOrAdmin(): boolean {
    const user = this.authService.currentUserSignal();
    if (!user) return false;
    if (user.role === Role.ADMIN || user.role === Role.DIRECTOR) return true;
    return this.projectMembers().some(m => m.email === user.email && m.role === 'LEAD');
  }

  ngOnInit(): void {
    this.loadTasks();
    this.loadProjectMembers();
    this.initTaskForm();
    this.initTimesheetForm();
  }

  initTaskForm(): void {
    this.taskForm = this.fb.group({
      title: ['', [Validators.required, Validators.maxLength(255)]],
      description: [''],
      startDate: ['', [Validators.required]],
      endDate: ['', [Validators.required]],
      priority: [TaskPriority.MEDIUM, [Validators.required]],
      status: [TaskStatus.TODO, [Validators.required]],
      estimatedHours: [0, [Validators.required, Validators.min(0)]],
      assigneeId: [null],
      parentTaskId: [null]
    });
  }

  initTimesheetForm(): void {
    this.timesheetForm = this.fb.group({
      date: [new Date().toISOString().substring(0, 10), [Validators.required]],
      hoursWorked: ['', [Validators.required, Validators.min(0.01), Validators.max(24)]],
      description: ['', [Validators.required, Validators.minLength(5)]]
    });
  }

  loadTasks(): void {
    this.isLoading.set(true);
    this.taskService.getProjectTasks(this.projectId).subscribe({
      next: (data) => {
        this.tasks.set(data);
        this.filterColumns(data);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false)
    });
  }

  loadProjectMembers(): void {
    this.projectService.getProjectMembers(this.projectId).subscribe({
      next: (data) => this.projectMembers.set(data),
      error: () => {}
    });
  }

  filterColumns(allTasks: Task[]): void {
    this.todoTasks.set(allTasks.filter(t => t.status === TaskStatus.TODO));
    this.inProgressTasks.set(allTasks.filter(t => t.status === TaskStatus.IN_PROGRESS));
    this.inReviewTasks.set(allTasks.filter(t => t.status === TaskStatus.IN_REVIEW));
    this.doneTasks.set(allTasks.filter(t => t.status === TaskStatus.DONE));
  }

  // Task creation/edition actions
  toggleTaskForm(task?: Task): void {
    if (task) {
      this.editingTaskId.set(task.id);
      this.taskForm.patchValue({
        title: task.title,
        description: task.description,
        startDate: task.startDate,
        endDate: task.endDate,
        priority: task.priority,
        status: task.status,
        estimatedHours: task.estimatedHours,
        assigneeId: task.assigneeId || null,
        parentTaskId: task.parentTaskId || null
      });
    } else {
      this.editingTaskId.set(null);
      this.taskForm.reset({
        priority: TaskPriority.MEDIUM,
        status: TaskStatus.TODO,
        estimatedHours: 0
      });
    }
    this.showTaskForm.set(!this.showTaskForm());
  }

  onSubmitTask(): void {
    if (this.taskForm.invalid) return;

    this.isLoading.set(true);
    const taskData = this.taskForm.value;

    const action$ = this.editingTaskId() 
      ? this.taskService.updateTask(this.editingTaskId()!, taskData)
      : this.taskService.createTask(this.projectId, taskData);

    action$.subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open(this.editingTaskId() ? 'Tâche mise à jour !' : 'Tâche créée avec succès !', 'Fermer', { duration: 3000 });
        this.showTaskForm.set(false);
        this.loadTasks();
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || "Erreur lors de l'enregistrement de la tâche";
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }

  onDeleteTask(taskId: number): void {
    if (!confirm('Êtes-vous sûr de vouloir supprimer cette tâche ?')) return;

    this.isLoading.set(true);
    this.taskService.deleteTask(taskId).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Tâche supprimée avec succès !', 'Fermer', { duration: 3000 });
        this.loadTasks();
      },
      error: () => this.isLoading.set(false)
    });
  }

  changeTaskStatus(task: Task, newStatus: TaskStatus): void {
    this.isLoading.set(true);
    const updatedTask = {
      title: task.title,
      description: task.description,
      startDate: task.startDate,
      endDate: task.endDate,
      priority: task.priority,
      status: newStatus,
      estimatedHours: task.estimatedHours,
      assigneeId: task.assigneeId || null,
      parentTaskId: task.parentTaskId || null
    };

    this.taskService.updateTask(task.id, updatedTask).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Statut mis à jour !', 'Fermer', { duration: 2000 });
        this.loadTasks();
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || "Erreur de mise à jour du statut";
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }

  // Timesheet actions
  openTimesheetModal(task: Task, event: Event): void {
    event.stopPropagation(); // Avoid card click triggers
    this.selectedTask.set(task);
    this.timesheetForm.reset({
      date: new Date().toISOString().substring(0, 10)
    });
    this.showTimesheetForm.set(true);
  }

  closeTimesheetModal(): void {
    this.showTimesheetForm.set(false);
    this.selectedTask.set(null);
  }

  onSubmitTimesheet(): void {
    if (this.timesheetForm.invalid || !this.selectedTask()) return;

    this.isLoading.set(true);
    const { date, hoursWorked, description } = this.timesheetForm.value;

    this.timesheetService.logTime(this.selectedTask()!.id, {
      date,
      hoursWorked: +hoursWorked,
      description
    }).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Feuille de temps enregistrée !', 'Fermer', { duration: 3000 });
        this.closeTimesheetModal();
        this.loadTasks(); // Reload to reflect changes in actualHours
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || "Erreur de saisie de temps";
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }
}
