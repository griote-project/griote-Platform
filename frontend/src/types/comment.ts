import type { WorkBadge } from "./author"

export interface ArticleComment {
  comment_id: number;
  article_id: number;
  content: string;
  created_at: string;
  author?: { user_id: number; first_name: string; last_name: string; badges?: WorkBadge[] };
}
