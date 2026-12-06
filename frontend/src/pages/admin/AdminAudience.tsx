import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Area, AreaChart, Bar, BarChart, CartesianGrid, Cell, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { m } from 'motion/react'

import { AdminPageHeader, AdminStatsCard, Segmented } from '@/components/admin'
import { ChartSkeleton, EmptyState, Panel, Ranked } from '@/components/admin/charts'
import { C, axisTick, fmtDay, number, tooltipStyle } from '@/components/admin/chartTheme'
import { Clock, Download, Globe, Group, TrendingUp } from '@/components/icons'
import { EASE } from '@/components/motion/primitives'
import { countryLabel, isAfrican } from '@/lib/geo'
import * as Analytics from '@/services/analytics.service'

const PERIODS = { '7 jours': 7, '30 jours': 30, '90 jours': 90 } as const
type Period = keyof typeof PERIODS

const DAYS = ['Dimanche', 'Lundi', 'Mardi', 'Mercredi', 'Jeudi', 'Vendredi', 'Samedi']
const WEEK_ORDER = [1, 2, 3, 4, 5, 6, 0]

const percent = (part: number, whole: number) => (whole ? Math.round((part / whole) * 100) : 0)

function ActivityHeatmap({ cells }: { cells: Analytics.HeatmapCell[] }) {
  const max = Math.max(...cells.map(cell => cell.event_count), 1)
  const lookup = new Map(cells.map(cell => [`${cell.day_of_week}-${cell.hour_of_day}`, cell.event_count]))
  return (
    <div className="overflow-x-auto">
      <div className="inline-flex gap-1.5">
        <div className="flex flex-col gap-[3px] pt-5">
          {WEEK_ORDER.map(day => <div key={day} className="flex h-5 w-9 items-center text-[11px] text-muted-foreground">{DAYS[day].slice(0, 3)}</div>)}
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
                    title={`${DAYS[day]} à ${hour} h : ${count} événements`}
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

  const activity = useQuery({ queryKey: ['aud/activity', days], queryFn: () => Analytics.getActivitySeries(days), staleTime: 120_000 })
  const signups = useQuery({ queryKey: ['aud/signups', days], queryFn: () => Analytics.getSignupSeries(days), staleTime: 120_000 })
  const geography = useQuery({ queryKey: ['aud/geo', days], queryFn: () => Analytics.getGeography(days), staleTime: 300_000 })
  const heatmap = useQuery({ queryKey: ['aud/heatmap', days], queryFn: () => Analytics.getActivityHeatmap(days), staleTime: 300_000 })
  const funnel = useQuery({ queryKey: ['aud/funnel'], queryFn: Analytics.getUserFunnel, staleTime: 300_000 })
  const overview = useQuery({ queryKey: ['aud/overview'], queryFn: Analytics.getOverview, staleTime: 30_000 })
  const topDepots = useQuery({ queryKey: ['aud/top-depots', days], queryFn: () => Analytics.getTopDepots(6, days), staleTime: 120_000 })
  const topArticles = useQuery({ queryKey: ['aud/top-articles', days], queryFn: () => Analytics.getTopArticles(6, days), staleTime: 120_000 })

  const countries = geography.data ?? []
  const totalEvents = countries.reduce((sum, row) => sum + row.total_events, 0)
  const africa = countries.filter(row => isAfrican(row.country_code))
  const africaShare = percent(africa.reduce((sum, row) => sum + row.total_events, 0), totalEvents)
  const visitors = countries.reduce((sum, row) => sum + row.unique_ips, 0)
  const eventTotal = (activity.data ?? []).reduce((sum, day) => sum + day.count, 0)
  const signupTotal = (signups.data ?? []).reduce((sum, day) => sum + day.count, 0)

  const rhythm = useMemo(() => {
    const cells = heatmap.data ?? []
    const byHour = Array.from({ length: 24 }, (_, hour) => ({ hour, count: 0 }))
    const byDay = DAYS.map((name, index) => ({ name, index, count: 0 }))
    for (const cell of cells) {
      byHour[cell.hour_of_day].count += cell.event_count
      byDay[cell.day_of_week].count += cell.event_count
    }
    const peakHour = byHour.reduce((best, item) => (item.count > best.count ? item : best), byHour[0])
    const peakDay = byDay.reduce((best, item) => (item.count > best.count ? item : best), byDay[0])
    return { byHour, byDay: WEEK_ORDER.map(day => byDay[day]), peakHour, peakDay, any: cells.some(cell => cell.event_count > 0) }
  }, [heatmap.data])

  const steps = funnel.data ? [
    { name: 'Inscrits', value: Number(funnel.data.signups) || 0 },
    { name: 'Se sont connectés', value: Number(funnel.data.logins) || 0 },
    { name: 'Ont déposé un mémoire', value: Number(funnel.data.uploaders) || 0 },
    { name: 'Ont téléchargé', value: Number(funnel.data.downloaders) || 0 },
  ] : []

  return (
    <div>
      <AdminPageHeader
        title="Audience"
        description="Qui visite la plateforme, d'où, et à quel moment"
        photo="graduation"
        action={<Segmented id="audience-period" tone="dark" options={Object.keys(PERIODS) as Period[]} value={period} onChange={setPeriod} />}
      />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <AdminStatsCard title="Activité enregistrée" value={number(eventTotal)} icon={<TrendingUp />} description={`sur ${period}`} />
        <AdminStatsCard title="Visiteurs distincts" value={number(visitors)} icon={<Group />} description={`${overview.data?.activeUsers24h ?? 0} membres actifs aujourd'hui`} />
        <AdminStatsCard title="Pays" value={countries.length} icon={<Globe />} description={countries.length ? `${africa.length} en Afrique` : undefined} />
        <AdminStatsCard title="Part de l'Afrique" value={`${africaShare} %`} icon={<Globe />} description="de l'activité" />
      </div>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1.7fr_1fr]">
        <Panel title="Fréquentation" description={`Activité par jour, ${period}`}>
          {activity.isLoading ? <ChartSkeleton height={260} /> : activity.data?.length ? (
            <ResponsiveContainer width="100%" height={260}>
              <AreaChart data={activity.data} margin={{ left: -12, right: 4, top: 8 }}>
                <defs>
                  <linearGradient id="g-activity" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor={C.accent} stopOpacity={0.26} /><stop offset="100%" stopColor={C.accent} stopOpacity={0} /></linearGradient>
                </defs>
                <CartesianGrid vertical={false} stroke={C.grid} />
                <XAxis dataKey="day" tickFormatter={fmtDay} tick={axisTick} tickLine={false} axisLine={false} minTickGap={32} />
                <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} />
                <Tooltip contentStyle={tooltipStyle} labelFormatter={value => fmtDay(String(value))} cursor={{ stroke: C.grid }} />
                <Area type="monotone" dataKey="count" name="Événements" stroke={C.accent} strokeWidth={2.5} fill="url(#g-activity)" />
              </AreaChart>
            </ResponsiveContainer>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Afrique et reste du monde">
          {geography.isLoading ? <ChartSkeleton height={160} /> : totalEvents ? (
            <div className="space-y-5">
              <div>
                <p className="text-5xl font-semibold tracking-[-0.04em]">{africaShare} %</p>
                <p className="mt-1 text-sm text-muted-foreground">de l'activité vient d'un pays africain</p>
              </div>
              <div className="flex h-3 overflow-hidden rounded-full bg-secondary">
                <m.div className="h-full origin-left bg-accent" style={{ width: `${africaShare}%` }} initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ duration: 1, ease: EASE }} />
              </div>
              <ul className="space-y-2 text-sm">
                <li className="flex justify-between"><span className="flex items-center gap-2"><span className="size-2.5 rounded-full bg-accent" /> Afrique</span><strong className="tabular-nums">{africa.length} pays</strong></li>
                <li className="flex justify-between"><span className="flex items-center gap-2"><span className="size-2.5 rounded-full bg-secondary ring-1 ring-border" /> Reste du monde</span><strong className="tabular-nums">{countries.length - africa.length} pays</strong></li>
              </ul>
            </div>
          ) : <EmptyState />}
        </Panel>
      </div>

      <Panel title="Pays d'origine" description="Nationalité des visites, d'après la connexion" className="mt-3">
        {geography.isLoading ? <ChartSkeleton height={240} /> : countries.length ? (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead>
                <tr className="border-b border-border text-xs text-muted-foreground">
                  <th className="py-2 pr-3 text-left font-medium">Pays</th>
                  <th className="w-1/3 py-2 pr-3 text-left font-medium">Part de l'activité</th>
                  <th className="py-2 pr-3 text-right font-medium">Événements</th>
                  <th className="py-2 pr-3 text-right font-medium">Visiteurs</th>
                  <th className="py-2 text-right font-medium">Membres</th>
                </tr>
              </thead>
              <tbody>
                {countries.slice(0, 12).map(row => {
                  const { flag, name } = countryLabel(row.country_code)
                  const share = percent(row.total_events, totalEvents)
                  return (
                    <tr key={row.country_code} className="border-b border-border/60 transition-colors hover:bg-secondary/60">
                      <td className="py-2.5 pr-3 font-medium"><span aria-hidden className="mr-2">{flag}</span>{name}</td>
                      <td className="py-2.5 pr-3">
                        <div className="flex items-center gap-3">
                          <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-secondary"><div className={isAfrican(row.country_code) ? 'h-full rounded-full bg-accent' : 'h-full rounded-full bg-ink'} style={{ width: `${share}%` }} /></div>
                          <span className="w-9 text-right text-xs tabular-nums text-muted-foreground">{share} %</span>
                        </div>
                      </td>
                      <td className="py-2.5 pr-3 text-right tabular-nums">{number(row.total_events)}</td>
                      <td className="py-2.5 pr-3 text-right tabular-nums">{number(row.unique_ips)}</td>
                      <td className="py-2.5 text-right tabular-nums">{number(row.unique_users)}</td>
                    </tr>
                  )
                })}
              </tbody>
            </table>
            <p className="mt-3 flex items-center gap-2 text-xs text-muted-foreground"><span className="size-2 rounded-full bg-accent" /> pays africain <span className="ml-3 size-2 rounded-full bg-ink" /> autre pays</p>
          </div>
        ) : <EmptyState />}
      </Panel>

      <div className="mt-3 grid gap-3 lg:grid-cols-2">
        <Panel title="Rythme de la semaine" description={rhythm.any ? `Les jours les plus actifs, avec ${rhythm.peakDay.name.toLowerCase()} en tête` : undefined}>
          {heatmap.isLoading ? <ChartSkeleton /> : rhythm.any ? (
            <ResponsiveContainer width="100%" height={220}>
              <BarChart data={rhythm.byDay} margin={{ left: -12, right: 4 }}>
                <CartesianGrid vertical={false} stroke={C.grid} />
                <XAxis dataKey="name" tickFormatter={(name: string) => name.slice(0, 3)} tick={axisTick} tickLine={false} axisLine={false} />
                <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} />
                <Tooltip contentStyle={tooltipStyle} cursor={{ fill: C.grid, opacity: 0.5 }} />
                <Bar dataKey="count" name="Événements" radius={[6, 6, 0, 0]}>
                  {rhythm.byDay.map(day => <Cell key={day.name} fill={day.index === rhythm.peakDay.index ? C.accent : C.ink} />)}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Rythme de la journée" description={rhythm.any ? `Pic d'activité vers ${rhythm.peakHour.hour} h` : undefined}>
          {heatmap.isLoading ? <ChartSkeleton /> : rhythm.any ? (
            <ResponsiveContainer width="100%" height={220}>
              <BarChart data={rhythm.byHour} margin={{ left: -12, right: 4 }}>
                <CartesianGrid vertical={false} stroke={C.grid} />
                <XAxis dataKey="hour" tickFormatter={(hour: number) => `${hour} h`} tick={axisTick} tickLine={false} axisLine={false} interval={2} />
                <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} />
                <Tooltip contentStyle={tooltipStyle} labelFormatter={hour => `${hour} h`} cursor={{ fill: C.grid, opacity: 0.5 }} />
                <Bar dataKey="count" name="Événements" radius={[4, 4, 0, 0]}>
                  {rhythm.byHour.map(item => <Cell key={item.hour} fill={item.hour === rhythm.peakHour.hour ? C.accent : C.ink} />)}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          ) : <EmptyState />}
        </Panel>
      </div>

      <Panel title="Carte de chaleur" description="Chaque case est une heure de la semaine, plus elle est foncée plus il y a de monde" className="mt-3">
        {heatmap.isLoading ? <ChartSkeleton height={190} /> : rhythm.any ? <ActivityHeatmap cells={heatmap.data ?? []} /> : <EmptyState />}
      </Panel>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1fr_1.2fr]">
        <Panel title="De la visite à l'action" description={`${signupTotal} inscriptions sur ${period}`}>
          {funnel.isLoading ? <ChartSkeleton height={200} /> : steps.some(step => step.value > 0) ? (
            <ol className="space-y-4">
              {steps.map((step, index) => (
                <li key={step.name}>
                  <div className="mb-1.5 flex items-baseline justify-between text-sm">
                    <span className="font-medium">{step.name}</span>
                    <span className="tabular-nums"><strong>{number(step.value)}</strong>{index > 0 && steps[0].value > 0 && <span className="ml-2 text-xs text-muted-foreground">{percent(step.value, steps[0].value)} % des inscrits</span>}</span>
                  </div>
                  <div className="h-3 overflow-hidden rounded-full bg-secondary">
                    <m.div className={index === 0 ? 'h-full origin-left rounded-full bg-ink' : 'h-full origin-left rounded-full bg-accent'} style={{ width: '100%', opacity: 1 - index * 0.16 }} initial={{ scaleX: 0 }} animate={{ scaleX: step.value / Math.max(steps[0].value, 1) }} transition={{ duration: 1, ease: EASE, delay: index * 0.08 }} />
                  </div>
                </li>
              ))}
            </ol>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Ce qui attire" description={`Contenus les plus lus, ${period}`}>
          {topDepots.isLoading || topArticles.isLoading ? <ChartSkeleton height={200} /> : (
            <div className="grid gap-6 sm:grid-cols-2">
              <div>
                <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold"><Download className="size-4 text-accent" /> Mémoires téléchargés</h3>
                {topDepots.data?.length ? (
                  <Ranked tone="ink" rows={topDepots.data.map(depot => ({ id: String(depot.depot_id), label: <Link to={`/depots/${depot.depot_id}`} className="transition-colors hover:text-accent">{depot.title}</Link>, value: depot.download_count }))} />
                ) : <EmptyState />}
              </div>
              <div>
                <h3 className="mb-3 flex items-center gap-2 text-sm font-semibold"><Clock className="size-4 text-accent" /> Articles lus</h3>
                {topArticles.data?.length ? (
                  <Ranked tone="ink" rows={topArticles.data.map(article => ({ id: String(article.article_id), label: <Link to={`/articles/${article.article_id}`} className="transition-colors hover:text-accent">{article.title}</Link>, value: article.view_count }))} />
                ) : <EmptyState />}
              </div>
            </div>
          )}
        </Panel>
      </div>

      <p className="mt-4 px-2 text-xs text-muted-foreground">
        Pas encore mesurés : la provenance du trafic (moteurs de recherche, réseaux), les appareils et la durée des visites.
      </p>
    </div>
  )
}
