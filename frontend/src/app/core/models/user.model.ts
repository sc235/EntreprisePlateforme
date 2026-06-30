export enum Role {
  ADMIN = 'ADMIN',
  DIRECTOR = 'DIRECTOR',
  PROJECT_MANAGER = 'PROJECT_MANAGER',
  EMPLOYEE = 'EMPLOYEE',
  CLIENT = 'CLIENT'
}

export interface User {
  email: string;
  role: Role;
  firstName: string;
  lastName: string;
}
