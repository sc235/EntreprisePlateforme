import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Project, ProjectMember } from '../models/project.model';
import { ProjectMemberRole } from '../models/project.model';

@Injectable({
  providedIn: 'root'
})
export class ProjectService {
  private http = inject(HttpClient);
  private readonly API_URL = 'http://localhost:8080/api/v1/projects';

  getProjects(): Observable<Project[]> {
    return this.http.get<Project[]>(this.API_URL);
  }

  getProjectById(id: number): Observable<Project> {
    return this.http.get<Project>(`${this.API_URL}/${id}`);
  }

  createProject(project: {
    name: string;
    description: string;
    startDate: string;
    endDate: string;
    managerId?: number;
  }): Observable<Project> {
    return this.http.post<Project>(this.API_URL, project);
  }

  getProjectMembers(projectId: number): Observable<ProjectMember[]> {
    return this.http.get<ProjectMember[]>(`${this.API_URL}/${projectId}/members`);
  }

  addProjectMember(projectId: number, memberRequest: {
    userId: number;
    role: ProjectMemberRole;
  }): Observable<ProjectMember> {
    return this.http.post<ProjectMember>(`${this.API_URL}/${projectId}/members`, memberRequest);
  }
}
