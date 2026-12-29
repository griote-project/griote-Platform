import { useEffect, useRef, useState } from "react"
import { useQuery } from "@tanstack/react-query"

import { Button } from "@/components/ui/button"
import { useNear } from "@/hooks/useNear"
import { fetchDepotPage } from "@/services/depot.service"

interface PicturePageProps {
  depotId: string
  documentId: string
  number: number
  width: number
  ratio: number
}

/** One page of a protected work, sent by the server as a picture and drawn on a canvas: there is no file or image to save. */
export function PicturePage({ depotId, documentId, number, width, ratio: guess }: PicturePageProps) {
  const { holder, near } = useNear()
  const canvas = useRef<HTMLCanvasElement>(null)
  const [ratio, setRatio] = useState(guess)
  const { data, isError, refetch } = useQuery({
    queryKey: ["depot-page", depotId, documentId, number],
    queryFn: () => fetchDepotPage(depotId, documentId, number),
    enabled: near,
    staleTime: Infinity,
    gcTime: 2 * 60_000,
    retry: 1,
  })

  useEffect(() => {
    const target = canvas.current
    if (!near || !data || !target) return
    const address = URL.createObjectURL(data)
    const picture = new Image()
    picture.onload = () => {
      setRatio(picture.naturalHeight / picture.naturalWidth)
      target.width = picture.naturalWidth
      target.height = picture.naturalHeight
      target.getContext("2d")?.drawImage(picture, 0, 0)
    }
    picture.src = address
    return () => {
      picture.onload = null
      URL.revokeObjectURL(address)
      target.width = 0
      target.height = 0
    }
  }, [data, near])

  return (
    <div ref={holder} data-page={number} className="relative mx-auto bg-white shadow-sm" style={{ width, height: width * ratio }}>
      <canvas ref={canvas} role="img" aria-label={`Page ${number}`} className="block size-full" />
      {isError && (
        <div className="absolute inset-0 grid place-content-center gap-3 text-center text-ink">
          <p>La page {number} n'est pas arrivée.</p>
          <Button variant="outline" onClick={() => void refetch()}>Réessayer</Button>
        </div>
      )}
    </div>
  )
}
