export interface Category {
  category_id: number;
  name: string;
  /** Added by a member and not reviewed by the team yet. */
  proposed?: boolean;
  created_at?: string;
}
