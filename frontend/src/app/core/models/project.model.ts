export enum ProjectStatus {
  PLANNED = 'PLANNED',
  IN_PROGRESS = 'IN_PROGRESS',
  ON_HOLD = 'ON_HOLD',
  COMPLETED = 'COMPLETED',
  ARCHIVED = 'ARCHIVED'
}

export enum ProjectMemberRole {
  LEAD = 'LEAD',
  DEVELOPER = 'DEVELOPER',
  QA = 'QA',
  VIEWER = 'VIEWER'
}

export interface Project {
  id: number;
  name: string;
  description: string;
  startDate: string;
  endDate: string;
  status: ProjectStatus;
  progressRate: number;
  managerEmail: string;
  managerName: string;
  createdAt: string;
}

export interface ProjectMember {
  memberId: number;
  userId: number;
  email: string;
  firstName: string;
  lastName: string;
  role: ProjectMemberRole;
  joinedAt: string;
}
