import { Component, Input, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSnackBar, MatSnackBarModule } from '@angular/material/snack-bar';
import { DocumentService } from '../../../core/services/document.service';
import { ProjectService } from '../../../core/services/project.service';
import { AuthService } from '../../../core/services/auth.service';
import { Document, DocumentVersion } from '../../../core/models/document.model';
import { ProjectMember } from '../../../core/models/project.model';
import { Role } from '../../../core/models/user.model';

@Component({
  selector: 'app-project-documents',
  standalone: true,
  imports: [
    CommonModule,
    MatCardModule,
    MatButtonModule,
    MatIconModule,
    MatSnackBarModule
  ],
  templateUrl: './project-documents.component.html',
  styleUrls: ['./project-documents.component.css']
})
export class ProjectDocumentsComponent implements OnInit {
  private documentService = inject(DocumentService);
  private projectService = inject(ProjectService);
  private authService = inject(AuthService);
  private snackBar = inject(MatSnackBar);

  @Input({ required: true }) projectId!: number;

  documents = signal<Document[]>([]);
  projectMembers = signal<ProjectMember[]>([]);
  isLoading = signal<boolean>(false);

  // Versions Modal
  showVersionsModal = signal<boolean>(false);
  selectedDoc = signal<Document | null>(null);
  versionsList = signal<DocumentVersion[]>([]);

  get isManagerOrAdmin(): boolean {
    const user = this.authService.currentUserSignal();
    if (!user) return false;
    if (user.role === Role.ADMIN || user.role === Role.DIRECTOR) return true;
    return this.projectMembers().some(m => m.email === user.email && m.role === 'LEAD');
  }

  ngOnInit(): void {
    this.loadDocuments();
    this.loadProjectMembers();
  }

  loadDocuments(): void {
    this.isLoading.set(true);
    this.documentService.getProjectDocuments(this.projectId).subscribe({
      next: (data) => {
        this.documents.set(data);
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

  onFileSelected(event: any): void {
    const fileList: FileList = event.target.files;
    if (fileList.length === 0) return;

    const file = fileList[0];
    this.isLoading.set(true);

    this.documentService.uploadDocument(this.projectId, file).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Fichier téléversé avec succès !', 'Fermer', { duration: 3000 });
        this.loadDocuments();
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || 'Erreur lors du téléversement';
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }

  downloadDocument(doc: Document, event: Event): void {
    event.stopPropagation();
    this.isLoading.set(true);

    this.documentService.downloadDocument(doc.id).subscribe({
      next: (blob) => {
        this.triggerFileDownload(blob, doc.name);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.snackBar.open('Erreur de téléchargement', 'Fermer', { duration: 4000 });
      }
    });
  }

  viewVersions(doc: Document, event: Event): void {
    event.stopPropagation();
    this.selectedDoc.set(doc);
    this.isLoading.set(true);

    this.documentService.getDocumentVersions(doc.id).subscribe({
      next: (versions) => {
        this.versionsList.set(versions);
        this.showVersionsModal.set(true);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false)
    });
  }

  closeVersionsModal(): void {
    this.showVersionsModal.set(false);
    this.selectedDoc.set(null);
    this.versionsList.set([]);
  }

  downloadVersion(version: DocumentVersion, docName: string): void {
    this.isLoading.set(true);
    this.documentService.downloadDocumentVersion(version.id).subscribe({
      next: (blob) => {
        this.triggerFileDownload(blob, `v${version.versionNumber}_${docName}`);
        this.isLoading.set(false);
      },
      error: () => {
        this.isLoading.set(false);
        this.snackBar.open('Erreur de téléchargement de version', 'Fermer', { duration: 4000 });
      }
    });
  }

  onDeleteDocument(docId: number, event: Event): void {
    event.stopPropagation();
    if (!confirm('Voulez-vous supprimer définitivement ce document et tout son historique ?')) return;

    this.isLoading.set(true);
    this.documentService.deleteDocument(docId).subscribe({
      next: () => {
        this.isLoading.set(false);
        this.snackBar.open('Document supprimé !', 'Fermer', { duration: 3000 });
        this.loadDocuments();
      },
      error: (err) => {
        this.isLoading.set(false);
        const errMsg = err.error?.message || 'Erreur lors de la suppression';
        this.snackBar.open(errMsg, 'Fermer', { duration: 5000 });
      }
    });
  }

  private triggerFileDownload(blob: Blob, fileName: string): void {
    const url = window.URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    window.URL.revokeObjectURL(url);
  }

  // Format Helper methods
  getFileIcon(filename: string): string {
    const ext = filename.split('.').pop()?.toLowerCase();
    switch (ext) {
      case 'pdf': return 'picture_as_pdf';
      case 'doc':
      case 'docx': return 'description';
      case 'xls':
      case 'xlsx': return 'table_chart';
      case 'ppt':
      case 'pptx': return 'slideshow';
      case 'png':
      case 'jpg':
      case 'jpeg':
      case 'gif': return 'image';
      case 'zip':
      case 'rar':
      case 'tar':
      case 'gz': return 'archive';
      default: return 'insert_drive_file';
    }
  }

  getFileClass(filename: string): string {
    const ext = filename.split('.').pop()?.toLowerCase();
    switch (ext) {
      case 'pdf': return 'pdf-color';
      case 'png':
      case 'jpg':
      case 'jpeg': return 'image-color';
      case 'zip':
      case 'rar': return 'archive-color';
      default: return 'file-color';
    }
  }

  formatSize(bytes: number): string {
    if (bytes === 0) return '0 Octets';
    const k = 1024;
    const sizes = ['Octets', 'Ko', 'Mo', 'Go'];
    const i = Math.floor(Math.log(bytes) / Math.log(k));
    return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i];
  }
}
