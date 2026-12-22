import { useState, type KeyboardEvent } from "react"

import { Plus, Xmark } from "@/components/icons"
import { Button } from "@/components/ui/button"
import { Input } from "@/components/ui/input"
import { cn } from "@/lib/utils"
import type { Tag } from "@/types/tag"

const MAX_TAGS = 8

const plain = (text: string) => text.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase().trim()

interface TagPickerProps {
  tags: Tag[]
  /** Ids of the chosen keywords. */
  value: string[]
  onChange: (value: string[]) => void
  /** Adds a keyword that is not in the list and resolves to it. */
  onCreate: (name: string) => Promise<Tag>
}

/** Chosen keywords as chips, a box that suggests the existing ones as you type and adds a new one on Enter. */
export function TagPicker({ tags, value, onChange, onCreate }: TagPickerProps) {
  const [text, setText] = useState("")
  const [busy, setBusy] = useState(false)
  const chosen = tags.filter((tag) => value.includes(String(tag.tag_id)))
  const typed = text.trim()
  const suggestions = tags
    .filter((tag) => !value.includes(String(tag.tag_id)) && (typed ? plain(tag.name).includes(plain(typed)) : true))
    .slice(0, typed ? 8 : 10)
  const exact = tags.find((tag) => plain(tag.name) === plain(typed))
  const full = value.length >= MAX_TAGS

  const add = (id: number) => {
    if (full || value.includes(String(id))) return
    onChange([...value, String(id)])
    setText("")
  }

  const submit = async () => {
    if (!typed || busy) return
    if (exact) return add(exact.tag_id)
    setBusy(true)
    try {
      add((await onCreate(typed)).tag_id)
    } finally {
      setBusy(false)
    }
  }

  const onKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== "Enter" && event.key !== ",") return
    event.preventDefault()
    void submit()
  }

  return (
    <div className="flex flex-col gap-3">
      {chosen.length > 0 && (
        <ul className="flex flex-wrap gap-2" aria-label="Mots-clés choisis">
          {chosen.map((tag) => (
            <li key={tag.tag_id} className="flex items-center gap-1 rounded-full bg-ink py-1 pr-1 pl-3.5 text-sm text-white">
              {tag.name}
              <button
                type="button"
                aria-label={`Retirer ${tag.name}`}
                onClick={() => onChange(value.filter((id) => id !== String(tag.tag_id)))}
                className="grid size-6 place-items-center rounded-full text-white/70 transition-colors hover:bg-white/15 hover:text-white"
              >
                <Xmark className="size-3.5" />
              </button>
            </li>
          ))}
        </ul>
      )}
      <div className="flex gap-2">
        <Input
          value={text}
          onChange={(event) => setText(event.target.value)}
          onKeyDown={onKeyDown}
          disabled={full}
          maxLength={50}
          enterKeyHint="done"
          placeholder={full ? `${MAX_TAGS} mots-clés au maximum` : "Écrivez un mot-clé"}
          aria-label="Ajouter un mot-clé"
          className="h-11 flex-1 rounded-lg text-base"
        />
        <Button type="button" variant="outline" className="h-11" onClick={() => void submit()} disabled={!typed || busy || full}>
          <Plus /> {exact || !typed ? "Choisir" : "Ajouter"}
        </Button>
      </div>
      {suggestions.length > 0 && !full && (
        <ul className="flex flex-wrap gap-2" aria-label="Suggestions">
          {suggestions.map((tag) => (
            <li key={tag.tag_id}>
              <button
                type="button"
                onClick={() => add(tag.tag_id)}
                className={cn("rounded-full border border-input bg-card px-3.5 py-1.5 text-sm transition-[background-color,border-color,transform] duration-200 hover:border-foreground/40 active:scale-95")}
              >
                {tag.name}
              </button>
            </li>
          ))}
        </ul>
      )}
      {typed && !exact && !full && <p className="text-sm text-muted-foreground">« {typed} » n'est pas dans la liste : « Ajouter » le crée pour vous.</p>}
    </div>
  )
}
