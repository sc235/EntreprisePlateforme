export interface Document {
  id: number;
  name: string;
  currentStorageKey: string;
  currentVersion: number;
  projectId: number;
  uploadedById?: number;
  uploadedByName: string;
  createdAt: string;
  updatedAt: string;
}

export interface DocumentVersion {
  id: number;
  versionNumber: number;
  storageKey: string;
  size: number; // in bytes
  uploadedById?: number;
  uploadedByName: string;
  uploadedAt: string;
}
