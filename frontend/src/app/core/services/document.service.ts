import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Document, DocumentVersion } from '../models/document.model';

@Injectable({
  providedIn: 'root'
})
export class DocumentService {
  private http = inject(HttpClient);
  private baseUrl = 'http://localhost:8080/api/v1';

  uploadDocument(projectId: number, file: File): Observable<Document> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<Document>(`${this.baseUrl}/projects/${projectId}/documents`, formData);
  }

  getProjectDocuments(projectId: number): Observable<Document[]> {
    return this.http.get<Document[]>(`${this.baseUrl}/projects/${projectId}/documents`);
  }

  getDocumentVersions(documentId: number): Observable<DocumentVersion[]> {
    return this.http.get<DocumentVersion[]>(`${this.baseUrl}/documents/${documentId}/versions`);
  }

  downloadDocument(documentId: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/documents/${documentId}/download`, {
      responseType: 'blob'
    });
  }

  downloadDocumentVersion(versionId: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/documents/versions/${versionId}/download`, {
      responseType: 'blob'
    });
  }

  deleteDocument(documentId: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/documents/${documentId}`);
  }
}
