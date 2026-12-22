import { useState } from "react"

import { Check, ChevronDown, Plus } from "@/components/icons"
import { Command, CommandEmpty, CommandGroup, CommandInput, CommandItem, CommandList } from "@/components/ui/command"
import { Popover, PopoverContent, PopoverTrigger } from "@/components/ui/popover"
import { cn } from "@/lib/utils"

export interface SearchOption {
  value: string
  label: string
  /** A short second line, such as the acronym of a school. */
  hint?: string
}

interface SearchSelectProps {
  id: string
  value: string
  options: SearchOption[]
  placeholder: string
  searchPlaceholder: string
  /** What the "add" row says, followed by what was typed: "Ajouter" gives « Ajouter « xyz » ». */
  addLabel: string
  /** Called with what the member typed when it is not in the list. */
  onCreate: (name: string) => void
  onChange: (value: string) => void
  invalid?: boolean
  disabled?: boolean
}

const plain = (text: string) => text.normalize("NFD").replace(/\p{Diacritic}/gu, "").toLowerCase().trim()

/** A list with a search box and, when nothing fits, a row that adds what was typed: never a dead end. */
export function SearchSelect({ id, value, options, placeholder, searchPlaceholder, addLabel, onCreate, onChange, invalid, disabled }: SearchSelectProps) {
  const [open, setOpen] = useState(false)
  const [search, setSearch] = useState("")
  const selected = options.find((option) => option.value === value)
  const typed = search.trim()
  const canAdd = typed.length >= 2 && !options.some((option) => plain(option.label) === plain(typed))

  const close = () => {
    setOpen(false)
    setSearch("")
  }

  return (
    <Popover open={open} onOpenChange={(next) => (next ? setOpen(true) : close())}>
      <PopoverTrigger asChild>
        <button
          id={id}
          type="button"
          role="combobox"
          aria-expanded={open}
          aria-invalid={invalid || undefined}
          disabled={disabled}
          className={cn(
            "flex h-11 w-full items-center justify-between gap-2 rounded-lg border bg-card px-3 text-left text-base outline-none transition-[border-color,box-shadow] focus-visible:border-primary focus-visible:ring-[3px] focus-visible:ring-ring/20 disabled:opacity-60",
            invalid ? "border-destructive" : "border-input",
          )}
        >
          <span className={cn("min-w-0 flex-1 truncate", !selected && "text-muted-foreground")}>{selected ? selected.label : placeholder}</span>
          <ChevronDown className="size-4 shrink-0 text-muted-foreground" />
        </button>
      </PopoverTrigger>
      <PopoverContent align="start" className="w-[var(--radix-popover-trigger-width)] p-0">
        <Command filter={(item, query) => (plain(item).includes(plain(query)) ? 1 : 0)}>
          <CommandInput value={search} onValueChange={setSearch} placeholder={searchPlaceholder} />
          <CommandList className="max-h-64">
            <CommandEmpty className="px-4 py-5 text-center text-sm text-muted-foreground">
              {canAdd ? "Aucun résultat." : "Écrivez le nom pour le chercher ou l'ajouter."}
            </CommandEmpty>
            <CommandGroup>
              {options.map((option) => (
                <CommandItem
                  key={option.value}
                  value={`${option.label} ${option.hint ?? ""}`}
                  onSelect={() => {
                    onChange(option.value)
                    close()
                  }}
                  className="gap-2 py-2.5"
                >
                  <Check className={cn("size-4 shrink-0", option.value === value ? "opacity-100" : "opacity-0")} />
                  <span className="min-w-0 flex-1">
                    <span className="block">{option.label}</span>
                    {option.hint && <span className="block text-xs opacity-70">{option.hint}</span>}
                  </span>
                </CommandItem>
              ))}
            </CommandGroup>
            {canAdd && (
              <CommandGroup forceMount>
                <CommandItem
                  forceMount
                  value={`__add__ ${typed}`}
                  onSelect={() => {
                    onCreate(typed)
                    close()
                  }}
                  className="gap-2 py-2.5 font-medium text-primary"
                >
                  <Plus className="size-4 shrink-0" />
                  <span className="min-w-0 flex-1 truncate">
                    {addLabel} « {typed} »
                  </span>
                </CommandItem>
              </CommandGroup>
            )}
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  )
}
