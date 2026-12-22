import api from '../lib/axios';
import type { Institution, InstitutionType } from '../types/institution';

export async function getInstitutions(): Promise<Institution[]> {
  const res = await api.get('/institutions');
  return res.data;
}

/** A member whose school is not in the list adds it; an existing name comes back as it is. */
export async function proposeInstitution(name: string, type: InstitutionType): Promise<Institution> {
  const res = await api.post('/institutions/proposals', { name, type });
  return res.data;
}

export interface InstitutionData {
  name?: string;
  acronym?: string;
  type?: InstitutionType;
}

export async function createInstitution(data: InstitutionData): Promise<Institution> {
  const res = await api.post('/institutions', data);
  return res.data;
}

export async function updateInstitution(id: number, data: InstitutionData): Promise<Institution> {
  const res = await api.patch(`/institutions/${id}`, data);
  return res.data;
}

export async function deleteInstitution(id: number): Promise<void> {
  await api.delete(`/institutions/${id}`);
}
