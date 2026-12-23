import { useMemo, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, Legend, Line, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { m } from 'motion/react'

import { AdminPageHeader, AdminStatsCard, Segmented } from '@/components/admin'
import { ChartSkeleton, EmptyState, Panel, Ranked } from '@/components/admin/charts'
import { C, axisTick, fmtDay, number, tooltipStyle } from '@/components/admin/chartTheme'
import { Clock, Download, Globe, Group, Journal, TrendingUp } from '@/components/icons'
import { EASE } from '@/components/motion/primitives'
import { countryLabel, isAfrican, regionOf } from '@/lib/geo'
import * as Analytics from '@/services/analytics.service'

const PERIODS = { '7 jours': 7, '30 jours': 30, '90 jours': 90 } as const
type Period = keyof typeof PERIODS

const DAYS = ['dimanche', 'lundi', 'mardi', 'mercredi', 'jeudi', 'vendredi', 'samedi']
const WEEK_ORDER = [1, 2, 3, 4, 5, 6, 0]

/** The API counts in UTC; the team and most readers are on Douala time. */
const LOCAL_OFFSET_HOURS = 1

const percent = (part: number, whole: number) => (whole ? Math.round((part / whole) * 100) : 0)
const plural = (count: number, one: string, many = `${one}s`) => `${number(count)} ${count > 1 ? many : one}`

interface LocalCell { day: number; hour: number; count: number }

/** A cell of the UTC heatmap, moved to local time: an hour past midnight belongs to the next day. */
function toLocal(cell: Analytics.HeatmapCell): LocalCell {
  const shifted = cell.hour_of_day + LOCAL_OFFSET_HOURS
  return { day: (cell.day_of_week + Math.floor(shifted / 24)) % 7, hour: shifted % 24, count: cell.event_count }
}

function Reading({ title, children }: { title: string; children: ReactNode }) {
  return (
    <p className="mb-4 rounded-xl bg-secondary px-4 py-3 text-sm leading-relaxed text-foreground/80">
      <strong className="font-semibold text-foreground">{title}</strong> {children}
    </p>
  )
}

function ActivityHeatmap({ cells }: { cells: LocalCell[] }) {
  const max = Math.max(...cells.map(cell => cell.count), 1)
  const lookup = new Map(cells.map(cell => [`${cell.day}-${cell.hour}`, cell.count]))
  return (
    <div className="overflow-x-auto">
      <div className="inline-flex gap-1.5">
        <div className="flex flex-col gap-[3px] pt-5">
          {WEEK_ORDER.map(day => <div key={day} className="flex h-5 w-9 items-center text-[11px] text-muted-foreground capitalize">{DAYS[day].slice(0, 3)}</div>)}
        </div>
        <div>
          <div className="mb-1 flex gap-[3px]">
            {Array.from({ length: 24 }, (_, hour) => <div key={hour} className="w-5 text-center text-[10px] text-muted-foreground">{hour % 3 === 0 ? hour : ''}</div>)}
          </div>
          {WEEK_ORDER.map(day => (
            <div key={day} className="mb-[3px] flex gap-[3px]">
              {Array.from({ length: 24 }, (_, hour) => {
                const count = lookup.get(`${day}-${hour}`) ?? 0
                return (
                  <div
                    key={hour}
                    title={`${DAYS[day]} à ${hour} h : ${plural(count, 'visiteur')}`}
                    className={count === 0 ? 'size-5 rounded-[4px] bg-secondary' : 'size-5 rounded-[4px] bg-accent'}
                    // The opacity is computed from the data: Tailwind cannot know it in advance.
                    style={count === 0 ? undefined : { opacity: 0.16 + (count / max) * 0.84 }}
                  />
                )
              })}
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}

export default function AdminAudience() {
  const [period, setPeriod] = useState<Period>('30 jours')
  const days = PERIODS[period]

  const visitors = useQuery({ queryKey: ['aud/visitors', days], queryFn: () => Analytics.getVisitorSeries(days), staleTime: 120_000 })
  const views = useQuery({ queryKey: ['aud/views', days], queryFn: () => Analytics.getViewSeries(days), staleTime: 120_000 })
  const downloads = useQuery({ queryKey: ['aud/downloads', days], queryFn: () => Analytics.getDownloadSeries(days), staleTime: 120_000 })
  const signups = useQuery({ queryKey: ['aud/signups', days], queryFn: () => Analytics.getSignupSeries(days), staleTime: 120_000 })
  const geography = useQuery({ queryKey: ['aud/geo', days], queryFn: () => Analytics.getGeography(days), staleTime: 300_000 })
  const heatmap = useQuery({ queryKey: ['aud/heatmap', days], queryFn: () => Analytics.getActivityHeatmap(days), staleTime: 300_000 })
  const funnel = useQuery({ queryKey: ['aud/funnel'], queryFn: Analytics.getUserFunnel, staleTime: 300_000 })
  const topDepots = useQuery({ queryKey: ['aud/top-depots', days], queryFn: () => Analytics.getTopDepots(6, days), staleTime: 120_000 })
  const topArticles = useQuery({ queryKey: ['aud/top-articles', days], queryFn: () => Analytics.getTopArticles(6, days), staleTime: 120_000 })

  const countries = useMemo(() => geography.data ?? [], [geography.data])
  const totalVisitors = countries.reduce((sum, row) => sum + row.unique_ips, 0)
  const africanVisitors = countries.filter(row => isAfrican(row.country_code)).reduce((sum, row) => sum + row.unique_ips, 0)
  const africaShare = percent(africanVisitors, totalVisitors)
  const readTotal = (views.data ?? []).reduce((sum, day) => sum + day.count, 0)
  const downloadTotal = (downloads.data ?? []).reduce((sum, day) => sum + day.count, 0)
  const signupTotal = (signups.data ?? []).reduce((sum, day) => sum + day.count, 0)
  const dailyAverage = Math.round(totalVisitors / days)

  const traffic = useMemo(() => {
    const byDay = new Map<string, { day: string; visitors: number; reads: number }>()
    for (const point of visitors.data ?? []) byDay.set(point.day, { day: point.day, visitors: point.count, reads: 0 })
    for (const point of views.data ?? []) byDay.set(point.day, { ...(byDay.get(point.day) ?? { day: point.day, visitors: 0 }), reads: point.count })
    return [...byDay.values()].sort((a, b) => a.day.localeCompare(b.day))
  }, [visitors.data, views.data])
  const busiest = traffic.reduce<(typeof traffic)[number] | null>((best, day) => (!best || day.visitors > best.visitors ? day : best), null)

  const regions = useMemo(() => {
    const totals = new Map<string, number>()
    for (const row of countries) totals.set(regionOf(row.country_code), (totals.get(regionOf(row.country_code)) ?? 0) + row.unique_ips)
    return [...totals.entries()].map(([name, count]) => ({ name, count })).sort((a, b) => b.count - a.count)
  }, [countries])

  const rhythm = useMemo(() => {
    const cells = (heatmap.data ?? []).map(toLocal)
    const byHour = Array.from({ length: 24 }, (_, hour) => ({ hour, count: 0 }))
    const byDay = DAYS.map((name, index) => ({ name, index, count: 0 }))
    for (const cell of cells) {
      byHour[cell.hour].count += cell.count
      byDay[cell.day].count += cell.count
    }
    const peakHour = byHour.reduce((best, item) => (item.count > best.count ? item : best), byHour[0])
    const peakDay = byDay.reduce((best, item) => (item.count > best.count ? item : best), byDay[0])
    return { cells, byHour, byDay: WEEK_ORDER.map(day => byDay[day]), peakHour, peakDay, any: cells.some(cell => cell.count > 0) }
  }, [heatmap.data])

  const steps = funnel.data ? [
    { name: 'Se sont inscrits', value: Number(funnel.data.signups) || 0 },
    { name: 'Se sont connectés', value: Number(funnel.data.logins) || 0 },
    { name: 'Ont déposé un travail', value: Number(funnel.data.uploaders) || 0 },
    { name: 'Ont téléchargé un texte', value: Number(funnel.data.downloaders) || 0 },
  ] : []

  const leader = countries[0] && countryLabel(countries[0].country_code)

  return (
    <div>
      <AdminPageHeader
        title="Audience"
        description="Qui vient sur la plateforme, d'où, et à quel moment"
        photo="graduation"
        action={<Segmented id="audience-period" tone="dark" options={Object.keys(PERIODS) as Period[]} value={period} onChange={setPeriod} />}
      />

      <p className="mb-3 px-1 text-sm leading-relaxed text-muted-foreground">
        Un <strong className="font-semibold text-foreground">visiteur</strong> est une personne comptée une seule fois, même si elle revient plusieurs fois ou ouvre plusieurs pages. Les robots des moteurs de recherche et les sondes de surveillance ne sont pas comptés.
      </p>

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <AdminStatsCard title="Visiteurs" value={number(totalVisitors)} icon={<Group />} description={totalVisitors ? `environ ${number(dailyAverage)} par jour, sur ${period}` : `sur ${period}`} />
        <AdminStatsCard title="Lectures" value={number(readTotal)} icon={<Journal />} description="mémoires, publications et articles ouverts" />
        <AdminStatsCard title="Téléchargements" value={number(downloadTotal)} icon={<Download />} description="textes intégraux téléchargés par des membres" />
        <AdminStatsCard title="Inscriptions" value={number(signupTotal)} icon={<TrendingUp />} description="nouveaux comptes créés" />
      </div>

      <Panel title="Fréquentation" description={`Visiteurs et lectures par jour, ${period}`} className="mt-3">
        {visitors.isLoading || views.isLoading ? <ChartSkeleton height={260} /> : traffic.length ? (
          <>
            {busiest && busiest.visitors > 0 && (
              <Reading title="À retenir.">
                Le jour le plus fréquenté est le <strong>{fmtDay(busiest.day)}</strong>, avec {plural(busiest.visitors, 'visiteur')}.
              </Reading>
            )}
            <ResponsiveContainer width="100%" height={260}>
              <AreaChart data={traffic} margin={{ left: -12, right: 4, top: 8 }}>
                <defs>
                  <linearGradient id="g-visitors" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor={C.accent} stopOpacity={0.26} /><stop offset="100%" stopColor={C.accent} stopOpacity={0} /></linearGradient>
                </defs>
                <CartesianGrid vertical={false} stroke={C.grid} />
                <XAxis dataKey="day" tickFormatter={fmtDay} tick={axisTick} tickLine={false} axisLine={false} minTickGap={32} />
                <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} allowDecimals={false} />
                <Tooltip contentStyle={tooltipStyle} labelFormatter={value => fmtDay(String(value))} cursor={{ stroke: C.grid }} />
                <Legend verticalAlign="top" align="left" iconType="circle" height={28} />
                <Area type="monotone" dataKey="visitors" name="Visiteurs" stroke={C.accent} strokeWidth={2.5} fill="url(#g-visitors)" />
                <Line type="monotone" dataKey="reads" name="Lectures" stroke={C.ink} strokeWidth={2} dot={false} />
              </AreaChart>
            </ResponsiveContainer>
          </>
        ) : <EmptyState />}
      </Panel>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1fr_1.2fr]">
        <Panel title="D'où viennent-ils ?" description="Part des visiteurs par grande région">
          {geography.isLoading ? <ChartSkeleton height={240} /> : totalVisitors ? (
            <div className="space-y-5">
              <div>
                <p className="text-5xl font-semibold tracking-[-0.04em]">{africaShare} %</p>
                <p className="mt-1 text-sm text-muted-foreground">des visiteurs sont en Afrique{leader ? <>, {leader.name} en tête</> : null}.</p>
              </div>
              <div className="flex h-3 overflow-hidden rounded-full bg-secondary">
                <m.div className="h-full origin-left bg-accent" style={{ width: `${africaShare}%` }} initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ duration: 1, ease: EASE }} />
              </div>
              <Ranked
                tone="ink"
                rows={regions.map(region => ({
                  id: region.name,
                  label: region.name,
                  value: region.count,
                  display: `${plural(region.count, 'visiteur')} · ${percent(region.count, totalVisitors)} %`,
                }))}
              />
            </div>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Pays d'origine" description="Les dix pays qui comptent le plus de visiteurs, d'après l'adresse de connexion">
          {geography.isLoading ? <ChartSkeleton height={240} /> : countries.length ? (
            <div className="overflow-x-auto">
              <table className="w-full text-sm">
                <thead>
                  <tr className="border-b border-border text-xs text-muted-foreground">
                    <th className="py-2 pr-3 text-left font-medium">Pays</th>
                    <th className="w-2/5 py-2 pr-3 text-left font-medium">Visiteurs</th>
                    <th className="py-2 text-right font-medium" title="Lectures, téléchargements, inscriptions, connexions et dépôts">Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {countries.slice(0, 10).map(row => {
                    const { flag, name } = countryLabel(row.country_code)
                    const share = percent(row.unique_ips, totalVisitors)
                    return (
                      <tr key={row.country_code} className="border-b border-border/60 transition-colors hover:bg-secondary/60">
                        <td className="py-2.5 pr-3 font-medium"><span aria-hidden className="mr-2">{flag}</span>{name}</td>
                        <td className="py-2.5 pr-3">
                          <div className="flex items-center gap-3">
                            <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-secondary"><div className={isAfrican(row.country_code) ? 'h-full rounded-full bg-accent' : 'h-full rounded-full bg-ink'} style={{ width: `${share}%` }} /></div>
                            <span className="w-24 text-right text-xs tabular-nums text-muted-foreground"><strong className="text-foreground">{number(row.unique_ips)}</strong> · {share} %</span>
                          </div>
                        </td>
                        <td className="py-2.5 text-right tabular-nums">{number(row.total_events)}</td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
              <p className="mt-3 flex items-center gap-2 text-xs text-muted-foreground"><span className="size-2 rounded-full bg-accent" /> pays africain <span className="ml-3 size-2 rounded-full bg-ink" /> autre pays</p>
            </div>
          ) : <EmptyState />}
        </Panel>
      </div>

      <Panel title="Quand viennent-ils ?" description="Nombre de visiteurs présents, en heure de Douala" className="mt-3">
        {heatmap.isLoading ? <ChartSkeleton height={220} /> : rhythm.any ? (
          <>
            <Reading title="À retenir.">
              L'affluence est la plus forte le <strong>{rhythm.peakDay.name}</strong>, et surtout vers <strong>{rhythm.peakHour.hour} h</strong>.
            </Reading>
            <div className="grid gap-6 lg:grid-cols-2">
              <div>
                <h3 className="mb-2 text-sm font-semibold">Par jour de la semaine</h3>
                <ResponsiveContainer width="100%" height={200}>
                  <BarChart data={rhythm.byDay} margin={{ left: -12, right: 4 }}>
                    <CartesianGrid vertical={false} stroke={C.grid} />
                    <XAxis dataKey="name" tickFormatter={(name: string) => name.slice(0, 3)} tick={axisTick} tickLine={false} axisLine={false} />
                    <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} allowDecimals={false} />
                    <Tooltip contentStyle={tooltipStyle} cursor={{ fill: C.grid, opacity: 0.5 }} />
                    <Bar dataKey="count" name="Visiteurs présents" radius={[6, 6, 0, 0]}>
                      {rhythm.byDay.map(day => <Cell key={day.name} fill={day.index === rhythm.peakDay.index ? C.accent : C.ink} />)}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
              <div>
                <h3 className="mb-2 text-sm font-semibold">Par heure de la journée</h3>
                <ResponsiveContainer width="100%" height={200}>
                  <BarChart data={rhythm.byHour} margin={{ left: -12, right: 4 }}>
                    <CartesianGrid vertical={false} stroke={C.grid} />
                    <XAxis dataKey="hour" tickFormatter={(hour: number) => `${hour} h`} tick={axisTick} tickLine={false} axisLine={false} interval={2} />
                    <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} allowDecimals={false} />
                    <Tooltip contentStyle={tooltipStyle} labelFormatter={hour => `${hour} h`} cursor={{ fill: C.grid, opacity: 0.5 }} />
                    <Bar dataKey="count" name="Visiteurs présents" radius={[4, 4, 0, 0]}>
                      {rhythm.byHour.map(item => <Cell key={item.hour} fill={item.hour === rhythm.peakHour.hour ? C.accent : C.ink} />)}
                    </Bar>
                  </BarChart>
                </ResponsiveContainer>
              </div>
            </div>
            <details className="mt-5">
              <summary className="cursor-pointer text-sm font-medium text-accent">Voir heure par heure</summary>
              <p className="mt-2 mb-3 text-sm text-muted-foreground">Chaque case est une heure de la semaine : plus elle est foncée, plus il y avait de visiteurs.</p>
              <ActivityHeatmap cells={rhythm.cells} />
            </details>
          </>
        ) : <EmptyState />}
      </Panel>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1fr_1.2fr]">
        <Panel title="Du compte à l'action" description="Ce que font les membres inscrits (depuis toujours)">
          {funnel.isLoading ? <ChartSkeleton height={200} /> : steps.some(step => step.value > 0) ? (
            <ol className="space-y-4">
              {steps.map((step, index) => (
                <li key={step.name}>
                  <div className="mb-1.5 flex items-baseline justify-between gap-3 text-sm">
                    <span className="font-medium">{step.name}</span>
                    <span className="tabular-nums"><strong>{number(step.value)}</strong>{index > 0 && steps[0].value > 0 && <span className="ml-2 text-xs text-muted-foreground">{percent(step.value, steps[0].value)} % des inscrits</span>}</span>
                  </div>
                  <div className="h-3 overflow-hidden rounded-full bg-secondary">
                    <m.div className={index === 0 ? 'h-full origin-left rounded-full bg-ink' : 'h-full origin-left rounded-full bg-accent'} style={{ width: `${percent(step.value, Math.max(steps[0].value, 1))}%`, minWidth: step.value > 0 ? 6 : 0 }} initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ duration: 0.9, ease: EASE, delay: index * 0.08 }} />
                  </div>
                </li>
              ))}
            </ol>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Ce qui attire" description={`Les contenus les plus consultés, ${period}`}>
          {topDepots.isLoading || topArticles.isLoading ? <ChartSkeleton height={200} /> : (
            <div className="grid gap-6 sm:grid-cols-2">
              <div>
                <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold"><Download className="size-4 text-accent" /> Les plus téléchargés</h3>
                {topDepots.data?.length ? (
                  <Ranked tone="ink" rows={topDepots.data.map(depot => ({ id: String(depot.depot_id), label: <Link to={`/depots/${depot.depot_id}`} className="transition-colors hover:text-accent">{depot.title}</Link>, value: depot.download_count }))} />
                ) : <EmptyState />}
              </div>
              <div>
                <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold"><Clock className="size-4 text-accent" /> Les articles les plus lus</h3>
                {topArticles.data?.length ? (
                  <Ranked tone="ink" rows={topArticles.data.map(article => ({ id: String(article.article_id), label: <Link to={`/articles/${article.article_id}`} className="transition-colors hover:text-accent">{article.title}</Link>, value: article.view_count }))} />
                ) : <EmptyState />}
              </div>
            </div>
          )}
        </Panel>
      </div>

      <p className="mt-4 flex items-start gap-2 px-2 text-xs text-muted-foreground">
        <Globe className="mt-0.5 size-3.5 shrink-0" />
        <span>Pas encore mesurés : la provenance du trafic (moteurs de recherche, réseaux sociaux), les appareils et la durée des visites. Les adresses des visiteurs sont effacées après 90 jours : au-delà, les visiteurs ne peuvent plus être comptés.</span>
      </p>
    </div>
  )
}
