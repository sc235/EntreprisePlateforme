import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Timesheet } from '../models/timesheet.model';

@Injectable({
  providedIn: 'root'
})
export class TimesheetService {
  private http = inject(HttpClient);
  private baseUrl = 'http://localhost:8080/api/v1';

  logTime(taskId: number, timesheet: { date: string; hoursWorked: number; description: string }): Observable<Timesheet> {
    return this.http.post<Timesheet>(`${this.baseUrl}/tasks/${taskId}/timesheets`, timesheet);
  }

  getTaskTimesheets(taskId: number): Observable<Timesheet[]> {
    return this.http.get<Timesheet[]>(`${this.baseUrl}/tasks/${taskId}/timesheets`);
  }

  getMyTimesheets(): Observable<Timesheet[]> {
    return this.http.get<Timesheet[]>(`${this.baseUrl}/timesheets/my`);
  }
}
