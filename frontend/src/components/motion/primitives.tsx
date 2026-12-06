import { useEffect, useRef, type ElementType, type ReactNode } from "react"
import {
  animate,
  m,
  useInView,
  useMotionValue,
  useReducedMotion,
  useScroll,
  useSpring,
  useTransform,
  type Variants,
} from "motion/react"

import { cn } from "@/lib/utils"

/** The curve every entrance shares: quick start, long settle, like a title card in a film. */
export const EASE = [0.16, 1, 0.3, 1] as const

interface RevealProps {
  children: ReactNode
  className?: string
  delay?: number
  y?: number
}

/** Fades and lifts its content once, when it scrolls into view. */
export function Reveal({ children, className, delay = 0, y = 28 }: RevealProps) {
  return (
    <m.div
      className={className}
      initial={{ opacity: 0, y }}
      whileInView={{ opacity: 1, y: 0 }}
      viewport={{ once: true, margin: "0px 0px -10% 0px" }}
      transition={{ duration: 0.9, ease: EASE, delay }}
    >
      {children}
    </m.div>
  )
}

const listVariants: Variants = {
  hidden: {},
  show: { transition: { staggerChildren: 0.07 } },
}

const itemVariants: Variants = {
  hidden: { opacity: 0, y: 24 },
  show: { opacity: 1, y: 0, transition: { duration: 0.8, ease: EASE } },
}

/** Children appear one after the other as the list enters the screen. */
export function Stagger({ children, className }: { children: ReactNode; className?: string }) {
  const ref = useRef<HTMLDivElement>(null)
  const inView = useInView(ref, { once: true, margin: "0px 0px -8% 0px" })
  // `animate` rather than `whileInView`: items that arrive later, once their data has loaded, still inherit "show".
  return (
    <m.div ref={ref} className={className} variants={listVariants} initial="hidden" animate={inView ? "show" : "hidden"}>
      {children}
    </m.div>
  )
}

export function StaggerItem({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <m.div className={className} variants={itemVariants}>
      {children}
    </m.div>
  )
}

interface SplitWordsProps {
  text: string
  className?: string
  as?: ElementType
  delay?: number
  /** Words that carry the accent: written in italics. */
  emphasis?: string[]
  inView?: boolean
}

/** A headline whose words rise out of a mask, one by one. */
export function SplitWords({ text, className, as = "h1", delay = 0, emphasis = [], inView = false }: SplitWordsProps) {
  const Tag = as
  const ref = useRef<HTMLElement>(null)
  const visible = useInView(ref, { once: true, margin: "0px 0px -10% 0px" })
  const play = inView ? visible : true
  const words = text.split(" ")
  return (
    <Tag ref={ref} className={className} aria-label={text}>
      {words.map((word, index) => (
        <span key={index} className="inline-block overflow-hidden align-bottom pb-[0.12em] -mb-[0.12em]" aria-hidden>
          <m.span
            className={cn("inline-block", emphasis.includes(word) && "accent-word")}
            initial={{ y: "110%" }}
            animate={play ? { y: "0%" } : undefined}
            transition={{ duration: 1, ease: EASE, delay: delay + index * 0.06 }}
          >
            {word}
            {index < words.length - 1 ? " " : ""}
          </m.span>
        </span>
      ))}
    </Tag>
  )
}

interface CountUpProps {
  value: number
  className?: string
  suffix?: string
}

/** A figure that counts up to its value when it appears. */
export function CountUp({ value, className, suffix = "" }: CountUpProps) {
  const ref = useRef<HTMLSpanElement>(null)
  const inView = useInView(ref, { once: true })
  const reduce = useReducedMotion()

  useEffect(() => {
    if (!inView || !ref.current) return
    const node = ref.current
    if (reduce) {
      node.textContent = value.toLocaleString("fr-FR") + suffix
      return
    }
    const controls = animate(0, value, {
      duration: 1.6,
      ease: EASE,
      onUpdate: (latest) => {
        node.textContent = Math.round(latest).toLocaleString("fr-FR") + suffix
      },
    })
    return () => controls.stop()
  }, [inView, value, suffix, reduce])

  return (
    <span ref={ref} className={cn("tabular-nums", className)}>
      0{suffix}
    </span>
  )
}

/** Pulls its content a few pixels toward the pointer: a small sign that it can be pressed. */
export function Magnetic({ children, className, strength = 0.25 }: { children: ReactNode; className?: string; strength?: number }) {
  const x = useMotionValue(0)
  const y = useMotionValue(0)
  const sx = useSpring(x, { stiffness: 220, damping: 18, mass: 0.4 })
  const sy = useSpring(y, { stiffness: 220, damping: 18, mass: 0.4 })
  const reduce = useReducedMotion()

  return (
    <m.div
      className={cn("inline-block", className)}
      style={{ x: sx, y: sy }}
      onPointerMove={(event) => {
        if (reduce || event.pointerType !== "mouse") return
        const box = event.currentTarget.getBoundingClientRect()
        x.set((event.clientX - (box.left + box.width / 2)) * strength)
        y.set((event.clientY - (box.top + box.height / 2)) * strength)
      }}
      onPointerLeave={() => {
        x.set(0)
        y.set(0)
      }}
    >
      {children}
    </m.div>
  )
}

/** A strip that scrolls on its own and stops under the pointer. */
export function Marquee({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <div className={cn("group flex overflow-hidden [mask-image:linear-gradient(90deg,transparent,#000_8%,#000_92%,transparent)]", className)}>
      <div className="flex shrink-0 animate-marquee items-center gap-12 pr-12 group-hover:[animation-play-state:paused]">
        {children}
        {children}
      </div>
    </div>
  )
}

/** A thin gold line along the top of the screen that fills as the page is read. */
export function ScrollProgress() {
  const { scrollYProgress } = useScroll()
  const scaleX = useSpring(scrollYProgress, { stiffness: 120, damping: 28, mass: 0.3 })
  return <m.div className="fixed inset-x-0 top-0 z-[60] h-[3px] origin-left bg-accent" style={{ scaleX }} />
}

/** Shifts its content more slowly than the page scrolls, for depth. */
export function Parallax({ children, className, distance = 60 }: { children: ReactNode; className?: string; distance?: number }) {
  const ref = useRef<HTMLDivElement>(null)
  const { scrollYProgress } = useScroll({ target: ref, offset: ["start end", "end start"] })
  const y = useTransform(scrollYProgress, [0, 1], [distance, -distance])
  return (
    <div ref={ref} className={className}>
      <m.div style={{ y }}>{children}</m.div>
    </div>
  )
}
