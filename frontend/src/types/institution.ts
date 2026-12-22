export type InstitutionType = 'PUBLIC' | 'PRIVATE';

export interface Institution {
  institution_id: number;
  name: string;
  acronym?: string | null;
  type: InstitutionType;
  /** Added by a member and not reviewed by the team yet. */
  proposed?: boolean;
}
