export interface Timesheet {
  id: number;
  taskId: number;
  taskTitle: string;
  userId: number;
  userName: string;
  userEmail: string;
  date: string;
  hoursWorked: number;
  description: string;
  createdAt: string;
}
