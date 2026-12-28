import api from "../lib/axios"
import type { Depot } from "./admin.service"
import type { AuthorProfile } from "@/types/author"

export async function getAuthor(id: string): Promise<AuthorProfile> {
  const res = await api.get<AuthorProfile>(`/authors/${id}`)
  return res.data
}

export async function getAuthorWorks(id: string): Promise<Depot[]> {
  const res = await api.get<Depot[]>("/depots", { params: { owner_id: id, status: "PUBLISHED" } })
  return res.data
}

/** The message reaches the author by e-mail, with the sender's name and address so that they can answer. */
export async function writeToAuthor(id: string, message: string): Promise<void> {
  await api.post(`/authors/${id}/contact`, { message })
}
