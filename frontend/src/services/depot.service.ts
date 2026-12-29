import api from '../lib/axios';
import type { Depot } from './admin.service';
import type { Proof, ProofKind } from '@/types/proof';

/** The academic fields of a thesis, all optional: a draft may be incomplete. */
export interface AcademicFields {
  level?: 'MASTER';
  institution_type?: 'PUBLIC' | 'PRIVATE';
  institution?: string;
  discipline?: string;
  defense_year?: number;
  language?: string;
  supervisor?: string;
  /** Of a research publication. */
  research_unit?: string;
  doi?: string;
  venue?: string;
}

// Named one by one: the argument is the whole request, whose other fields must not be appended twice.
const academicKeys: (keyof AcademicFields)[] = ['level', 'institution_type', 'institution', 'discipline', 'defense_year', 'language', 'supervisor', 'research_unit', 'doi', 'venue'];

function appendAcademicFields(formData: FormData, data: AcademicFields): void {
  academicKeys.forEach((key) => {
    const value = data[key];
    if (value !== undefined && value !== '') formData.append(key, String(value));
  });
}

export interface CreateDepotData extends AcademicFields {
  title: string;
  description?: string;
  category_id?: string;
  tags?: string[];
  preview_image?: File;
  documents?: File[];
  status?: 'DRAFT' | 'PENDING' | 'PUBLISHED' | 'REJECTED' | 'ARCHIVED';
  kind?: 'THESIS' | 'PUBLICATION';
  supervisor_email?: string;
}

export interface UpdateDepotData extends AcademicFields {
  /** Empty removes the address. */
  supervisor_email?: string;
  title?: string;
  description?: string;
  category_id?: string;
  tags?: string[];
  preview_image?: File;
  documents?: File[];
}

export async function getDepots(): Promise<Depot[]> {
  const response = await api.get('/depots');
  return response.data;
}

export async function getMyDepots(): Promise<Depot[]> {
  const response = await api.get('/depots', {
    params: { owner_id: 'me' }
  });
  return response.data;
}

export async function getPublicDepots(): Promise<Depot[]> {
  const response = await api.get('/depots', {
    params: { status: 'PUBLISHED' }
  });
  return response.data;
}

/** By the words of its address or by its number. */
export async function getDepotById(id: string): Promise<Depot> {
  const response = await api.get(`/depots/${id}`);
  return response.data;
}

export async function createDepot(data: CreateDepotData): Promise<Depot> {
  const formData = new FormData();
  formData.append('title', data.title);
  if (data.description) {
    formData.append('description', data.description);
  }
  if (data.category_id) {
    formData.append('category_id', data.category_id);
  }
  // Backend expects tag_ids, not tags
  if (data.tags && data.tags.length > 0) {
    formData.append('tag_ids', JSON.stringify(data.tags));
  }
  if (data.preview_image) {
    formData.append('preview_image', data.preview_image);
  }
  if (data.status) {
    formData.append('status', data.status);
  }
  if (data.kind) {
    formData.append('kind', data.kind);
  }
  if (data.documents) {
    data.documents.forEach((doc) => {
      formData.append('documents', doc);
    });
  }
  if (data.supervisor_email !== undefined) formData.append('supervisor_email', data.supervisor_email);
  appendAcademicFields(formData, data);

  const response = await api.post('/depots', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
  return response.data;
}

export async function updateDepot(id: string, data: UpdateDepotData): Promise<Depot> {
  const formData = new FormData();
  if (data.title) {
    formData.append('title', data.title);
  }
  // Sent even when empty: that is how a summary or the last keyword is removed
  if (data.description !== undefined) {
    formData.append('description', data.description);
  }
  if (data.category_id) {
    formData.append('category_id', data.category_id);
  }
  // Backend expects tag_ids, not tags
  if (data.tags !== undefined) {
    formData.append('tag_ids', JSON.stringify(data.tags));
  }
  if (data.preview_image) {
    formData.append('preview_image', data.preview_image);
  }
  if (data.documents) {
    data.documents.forEach((doc) => {
      formData.append('documents', doc);
    });
  }
  if (data.supervisor_email !== undefined) formData.append('supervisor_email', data.supervisor_email);
  appendAcademicFields(formData, data);

  const response = await api.put(`/depots/${id}`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
  return response.data;
}

export async function deleteDepot(id: string): Promise<void> {
  await api.delete(`/depots/${id}`);
}

export async function uploadDepotDocument(depotId: string, file: File): Promise<void> {
  const formData = new FormData();
  formData.append('document', file);
  await api.post(`/depots/${depotId}/documents`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
}

export async function deleteDepotDocument(depotId: string, documentId: string): Promise<void> {
  await api.delete(`/depots/${depotId}/documents/${documentId}`);
}

/** The API refuses a submission whose author has not declared their rights and their supervisor's agreement. */
export async function submitDepotForReview(depotId: string, rightsConfirmed: boolean): Promise<Depot> {
  const response = await api.patch(`/depots/${depotId}/submit`, { rights_confirmed: rightsConfirmed });
  return response.data;
}

export async function approveDepot(depotId: string): Promise<Depot> {
  const response = await api.patch(`/depots/${depotId}/approve`);
  return response.data;
}

export async function rejectDepot(depotId: string, reason: string): Promise<Depot> {
  const response = await api.patch(`/depots/${depotId}/reject`, { reason });
  return response.data;
}

export async function archiveDepot(depotId: string): Promise<Depot> {
  const response = await api.patch(`/depots/${depotId}/archive`);
  return response.data;
}

export async function unarchiveDepot(depotId: string): Promise<Depot> {
  const response = await api.patch(`/depots/${depotId}/unarchive`);
  return response.data;
}

/**
 * The full text is for signed-in members: the API gives a short-lived ticket for one document, and the browser
 * saves the file itself from a plain link. It shows its own progress and works where a file built in memory
 * does not: phones, large files, the browsers inside messaging apps.
 */
export async function downloadDepotDocument(depotId: string, documentId: string): Promise<void> {
  const path = `/depots/${depotId}/documents/${documentId}`;
  const { data } = await api.post<{ ticket: string }>(`${path}/download-ticket`);
  const link = document.createElement('a');
  link.href = api.getUri({ url: `${path}/file`, params: { ticket: data.ticket } });
  link.rel = 'noopener';
  document.body.append(link);
  link.click();
  link.remove();
}

/** A document or a proof read from memory, to show it in the page instead of saving it. */
export async function fetchDepotDocument(depotId: string, documentId: string): Promise<Blob> {
  const response = await api.get(`/depots/${depotId}/documents/${documentId}/content`, { responseType: 'blob' });
  return response.data;
}

/** The author's choice, applied at once: a published work stays online. */
export async function setDepotDownloadable(depotId: string, downloadable: boolean): Promise<void> {
  await api.patch(`/depots/${depotId}/downloadable`, { downloadable });
}

/** How many pages a protected document has, and the height over the width of the first. */
export async function getDepotPages(depotId: string, documentId: string): Promise<{ count: number; ratio: number }> {
  const response = await api.get(`/depots/${depotId}/documents/${documentId}/pages`);
  return response.data;
}

/** One page of a protected document, as a picture that carries the reader's name. */
export async function fetchDepotPage(depotId: string, documentId: string, page: number): Promise<Blob> {
  const response = await api.get(`/depots/${depotId}/documents/${documentId}/pages/${page}`, { responseType: 'blob' });
  return response.data;
}

export async function fetchDepotProof(depotId: string, proofId: number): Promise<Blob> {
  const response = await api.get(`/depots/${depotId}/proofs/${proofId}/download`, { responseType: 'blob' });
  return response.data;
}

export interface Readiness {
  ready: boolean;
  missing: string[];
}

/** What is still missing before a draft can be sent to review. */
export async function getDepotReadiness(depotId: string): Promise<Readiness> {
  const response = await api.get<Readiness>(`/depots/${depotId}/readiness`);
  return response.data;
}

export async function getDepotProofs(depotId: string): Promise<Proof[]> {
  const response = await api.get<Proof[]>(`/depots/${depotId}/proofs`);
  return response.data;
}

export async function addDepotProof(depotId: string, kind: ProofKind, file: File): Promise<Proof> {
  const formData = new FormData();
  formData.append('kind', kind);
  formData.append('consent', 'true');
  formData.append('proof', file);
  const response = await api.post<Proof>(`/depots/${depotId}/proofs`, formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  });
  return response.data;
}

export async function removeDepotProof(depotId: string, proofId: number): Promise<void> {
  await api.delete(`/depots/${depotId}/proofs/${proofId}`);
}
