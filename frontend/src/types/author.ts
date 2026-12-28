/** The kinds of work a person has online; each one earns a badge of its own colour. */
export type WorkBadge = "THESIS" | "PUBLICATION"

/** The public page of an author. The address is there only when its owner chose to show it. */
export interface AuthorProfile {
  user_id: number | string
  first_name: string
  last_name: string
  bio?: string | null
  country?: string | null
  linkedin_url?: string | null
  github_url?: string | null
  website_url?: string | null
  profile_picture?: string | null
  email?: string | null
  contactable: boolean
  badges: WorkBadge[]
  member_since: string
}
