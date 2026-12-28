import { useState, type FormEvent } from "react"
import { Link, useParams } from "react-router-dom"
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query"
import { toast } from "sonner"

import { useAuth } from "@/auth/useAuth"
import { AuthorName } from "@/components/author/AuthorName"
import { DetailBand } from "@/components/content/DetailBand"
import { EmptyState } from "@/components/content/EmptyState"
import { ScrollProgress, SplitWords } from "@/components/motion/primitives"
import { Button } from "@/components/ui/button"
import { Textarea } from "@/components/ui/textarea"
import { usePageMeta } from "@/hooks/usePageMeta"
import { formatDate, fullName } from "@/lib/format"
import { useFallbackPhoto } from "@/lib/site/content"
import { assetUrl, initials } from "@/lib/assets"
import { getArticleById } from "@/services/article.service"
import { addComment, deleteComment, getComments, reportComment } from "@/services/comment.service"
import { sanitizeHtml } from "@/lib/sanitize"
import { DetailSkeleton } from "@/components/skeletons/ContentSkeletons"

function Comments({ articleId }: { articleId: number }) {
  const { user, isAuthenticated } = useAuth()
  const client = useQueryClient()
  const [text, setText] = useState("")
  const { data: comments = [] } = useQuery({ queryKey: ["comments", articleId], queryFn: () => getComments(articleId) })

  const refresh = () => client.invalidateQueries({ queryKey: ["comments", articleId] })
  const post = useMutation({
    mutationFn: () => addComment(articleId, text.trim()),
    onSuccess: () => {
      setText("")
      refresh()
    },
    onError: () => toast.error("Votre commentaire n'a pas pu être publié."),
  })
  const report = useMutation({
    mutationFn: (id: number) => reportComment(id),
    onSuccess: () => toast.success("Merci, l'équipe va examiner ce commentaire."),
  })
  const remove = useMutation({ mutationFn: (id: number) => deleteComment(id), onSuccess: refresh })

  const submit = (event: FormEvent) => {
    event.preventDefault()
    if (text.trim()) post.mutate()
  }

  return (
    <section className="mt-16 border-t border-border pt-10" aria-labelledby="comments-title">
      <h2 id="comments-title" className="mb-6 text-2xl">
        Commentaires {comments.length > 0 && <span className="text-muted-foreground">({comments.length})</span>}
      </h2>

      {isAuthenticated ? (
        <form onSubmit={submit} className="mb-10 flex flex-col gap-3">
          <Textarea value={text} onChange={(event) => setText(event.target.value)} placeholder="Votre commentaire" maxLength={2000} rows={3} aria-label="Votre commentaire" />
          <Button type="submit" className="self-end" disabled={!text.trim() || post.isPending}>
            Publier
          </Button>
        </form>
      ) : (
        <p className="mb-10 rounded-xl bg-secondary p-5 text-sm">
          <Link to="/connexion" className="font-semibold text-primary underline-offset-4 hover:underline">
            Connectez-vous
          </Link>{" "}
          pour commenter cet article.
        </p>
      )}

      <ul className="flex flex-col gap-6">
        {comments.map((comment) => (
          <li key={comment.comment_id} className="flex gap-4">
            <span className="grid size-10 shrink-0 place-items-center rounded-full bg-blue-soft text-sm font-semibold text-primary">
              {initials(comment.author?.first_name, comment.author?.last_name)}
            </span>
            <div className="min-w-0 flex-1">
              <p className="text-sm">
                {comment.author ? <AuthorName person={comment.author} className="align-bottom font-semibold" /> : <span className="font-semibold">Membre</span>}
                <span className="text-muted-foreground"> · {formatDate(comment.created_at)}</span>
              </p>
              <p className="mt-1 break-words whitespace-pre-line">{comment.content}</p>
              {isAuthenticated && (
                <div className="mt-2 flex gap-4 text-xs text-muted-foreground">
                  {String(comment.author?.user_id) !== String(user?.user_id) && (
                    <button className="hover:text-foreground" onClick={() => report.mutate(comment.comment_id)}>
                      Signaler
                    </button>
                  )}
                  {(user?.role === "ADMIN" || String(comment.author?.user_id) === String(user?.user_id)) && (
                    <button className="hover:text-destructive" onClick={() => remove.mutate(comment.comment_id)}>
                      Supprimer
                    </button>
                  )}
                </div>
              )}
            </div>
          </li>
        ))}
      </ul>
    </section>
  )
}

export default function ArticleDetail() {
  const { id = "" } = useParams()
  const fallbackPhoto = useFallbackPhoto()
  const { data: article, isLoading, isError } = useQuery({ queryKey: ["article", id], queryFn: () => getArticleById(id) })
  usePageMeta(article ? `${article.title} — Griote Project` : "Blog — Griote Project", article?.subtitle)

  if (isLoading) return <DetailSkeleton />
  if (isError || !article) {
    return (
      <div className="pt-20"><EmptyState
        title="Cet article est introuvable"
        action={
          <Button asChild variant="outline">
            <Link to="/articles">Retour au blog</Link>
          </Button>
        }
      /></div>
    )
  }

  return (
    <article>
      <ScrollProgress />
      <DetailBand back={{ to: "/articles", label: "Blog" }} src={assetUrl(article.cover_image_url) ?? fallbackPhoto(article.title)} field="articles.photo" className="max-w-3xl">
        <p className="mb-4 text-sm">
          <span className="rounded-full bg-white/15 px-2.5 py-0.5 text-xs font-semibold text-white">{article.category?.name ?? "Blog"}</span>
        </p>
        <SplitWords text={article.title} as="h1" className="text-[2rem] leading-[1.02] text-white sm:text-[3.2rem]" />
        {article.subtitle && <p className="mt-4 text-lg text-white/80">{article.subtitle}</p>}
        <div className="mt-6 flex items-center gap-3">
          <span className="grid size-10 place-items-center rounded-full bg-white text-sm font-semibold text-ink">{initials(article.author?.first_name, article.author?.last_name)}</span>
          <p className="text-sm leading-tight">
            <span className="block font-semibold">{fullName(article.author) || "L'équipe"}</span>
            <span className="text-white/70">
              {formatDate(article.published_at ?? article.created_at)}
              {article.read_time_minutes ? ` · ${article.read_time_minutes} min de lecture` : ""}
            </span>
          </p>
        </div>
      </DetailBand>

      <div className="mx-auto max-w-3xl px-5 py-10 sm:px-8 sm:py-14">
        <div className="prose-article" dangerouslySetInnerHTML={{ __html: sanitizeHtml(article.content) }} />
        <Comments articleId={article.article_id} />
      </div>
    </article>
  )
}
