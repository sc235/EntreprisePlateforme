import { Role } from './user.model';

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  email: string;
  role: Role;
  firstName: string;
  lastName: string;
}
