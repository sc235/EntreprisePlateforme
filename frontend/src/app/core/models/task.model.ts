export enum TaskPriority {
  LOW = 'LOW',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  CRITICAL = 'CRITICAL'
}

export enum TaskStatus {
  TODO = 'TODO',
  IN_PROGRESS = 'IN_PROGRESS',
  IN_REVIEW = 'IN_REVIEW',
  DONE = 'DONE'
}

export interface Task {
  id: number;
  title: string;
  description: string;
  startDate: string;
  endDate: string;
  priority: TaskPriority;
  status: TaskStatus;
  estimatedHours: number;
  actualHours: number;
  projectId: number;
  assigneeId?: number | null;
  assigneeName?: string;
  assigneeEmail?: string;
  parentTaskId?: number | null;
  parentTaskTitle?: string;
  subTasksCount: number;
}
