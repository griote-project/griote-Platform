import { useMemo, useState, type ReactNode } from 'react'
import { Link } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Area, AreaChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { m } from 'motion/react'

import { AdminPageHeader, AdminTabs, Segmented } from '@/components/admin'
import { ChartSkeleton, EmptyState, Insight, Panel, Ranked, Sparkline } from '@/components/admin/charts'
import { C, axisTick, fmtDay, number, tooltipStyle } from '@/components/admin/chartTheme'
import { ArrowRight, Download, Globe, Group, Journal, Lightbulb, ShieldCheck, TrendingUp } from '@/components/icons'
import { CountUp, EASE } from '@/components/motion/primitives'
import { countryLabel, isAfrican } from '@/lib/geo'
import { cn } from '@/lib/utils'
import * as Admin from '@/services/admin.service'
import * as Analytics from '@/services/analytics.service'

const PERIODS = { '30 jours': 30, '90 jours': 90, '1 an': 365 } as const
type Period = keyof typeof PERIODS

const STATUSES: Record<string, { label: string; color: string }> = {
  PUBLISHED: { label: 'Publiés', color: C.ink },
  PENDING: { label: 'En vérification', color: C.accent },
  CHANGES_REQUESTED: { label: 'À compléter', color: C.soft },
  DRAFT: { label: 'Brouillons', color: C.muted },
  REJECTED: { label: 'Refusés', color: '#d8d5ce' },
  ARCHIVED: { label: 'Archivés', color: '#e9e7e2' },
}

const ROLES: Record<string, { label: string; color: string }> = {
  USER: { label: 'Membres', color: C.ink },
  AUTHOR: { label: 'Auteurs vérifiés', color: C.accent },
  ADMIN: { label: 'Équipe', color: C.soft },
}

interface KpiProps {
  label: string
  value: number
  suffix?: string
  hint: ReactNode
  icon: ReactNode
  series?: { count: number }[]
  /** A share between 0 and 100, drawn as a bar when there is no series to draw. */
  meter?: number
  loading?: boolean
}

function Kpi({ label, value, suffix, hint, icon, series, meter, loading }: KpiProps) {
  return (
    <div className="flex flex-col justify-between gap-3 rounded-2xl bg-card p-5">
      <div className="flex items-center justify-between gap-3">
        <p className="text-sm text-muted-foreground">{label}</p>
        <span className="grid size-9 place-items-center rounded-full bg-gold-soft text-accent [&_svg]:size-[1.1rem]">{icon}</span>
      </div>
      <div>
        {loading ? <div className="h-10 w-28 animate-pulse rounded-lg bg-secondary" /> : <p className="text-4xl leading-none font-semibold tracking-[-0.04em] sm:text-[2.6rem]"><CountUp value={value} suffix={suffix} /></p>}
        <p className="mt-1.5 text-sm text-muted-foreground">{hint}</p>
      </div>
      {series && <Sparkline data={series} />}
      {meter !== undefined && (
        <div className="h-2 overflow-hidden rounded-full bg-secondary">
          <m.div className="h-full origin-left rounded-full bg-accent" style={{ width: `${meter}%` }} initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ duration: 1, ease: EASE }} />
        </div>
      )}
    </div>
  )
}

/** A stack of segments that says how a whole is divided, with its legend under it. */
function Split({ parts }: { parts: { key: string; label: string; color: string; count: number }[] }) {
  const total = parts.reduce((sum, part) => sum + part.count, 0)
  if (total === 0) return <EmptyState />
  return (
    <div>
      <div className="flex h-4 gap-0.5 overflow-hidden rounded-full">
        {parts.filter(part => part.count > 0).map((part, index) => (
          <m.div
            key={part.key}
            title={`${part.label} : ${part.count}`}
            className="h-full origin-left"
            style={{ width: `${(part.count / total) * 100}%`, background: part.color }}
            initial={{ scaleX: 0 }}
            animate={{ scaleX: 1 }}
            transition={{ duration: 0.9, ease: EASE, delay: index * 0.08 }}
          />
        ))}
      </div>
      <ul className="mt-4 grid grid-cols-2 gap-x-4 gap-y-2.5">
        {parts.map(part => (
          <li key={part.key} className="flex items-center gap-2 text-sm">
            <span className="size-2.5 shrink-0 rounded-full" style={{ background: part.color }} />
            <span className="min-w-0 flex-1 truncate text-muted-foreground">{part.label}</span>
            <span className="font-semibold tabular-nums">{part.count}</span>
          </li>
        ))}
      </ul>
    </div>
  )
}

export default function AdminDashboard() {
  const [period, setPeriod] = useState<Period>('30 jours')
  const [ranking, setRanking] = useState('viewed')
  const days = PERIODS[period]

  const dashboard = useQuery({ queryKey: ['dash/stats'], queryFn: Admin.getDashboardStats, staleTime: 60_000 })
  const overview = useQuery({ queryKey: ['dash/overview'], queryFn: Analytics.getOverview, staleTime: 30_000 })
  const registrations = useQuery({ queryKey: ['dash/registrations', days], queryFn: () => Admin.getUserRegistrationsTrend('day', days), staleTime: 120_000 })
  const creations = useQuery({ queryKey: ['dash/creations', days], queryFn: () => Admin.getDepotCreationsTrend('day', days), staleTime: 120_000 })
  const downloads = useQuery({ queryKey: ['dash/downloads', days], queryFn: () => Analytics.getDownloadSeries(days), staleTime: 120_000 })
  const geography = useQuery({ queryKey: ['dash/geo', days], queryFn: () => Analytics.getGeography(days), staleTime: 300_000 })

  const stats = dashboard.data
  const status = (key: string) => stats?.statuses.find(item => item.status === key)?.count ?? 0

  const growth = useMemo(() => {
    const byDay = new Map<string, { date: string; members: number; theses: number }>()
    for (const point of registrations.data?.trend ?? []) byDay.set(point.date, { date: point.date, members: point.count, theses: 0 })
    for (const point of creations.data?.trend ?? []) byDay.set(point.date, { ...(byDay.get(point.date) ?? { date: point.date, members: 0, theses: 0 }), theses: point.count })
    const days = [...byDay.values()].sort((a, b) => a.date.localeCompare(b.date))
    return days.map((day, index) => ({
      date: day.date,
      members: days.slice(0, index + 1).reduce((sum, item) => sum + item.members, 0),
      theses: days.slice(0, index + 1).reduce((sum, item) => sum + item.theses, 0),
    }))
  }, [registrations.data, creations.data])

  const downloadTotal = (downloads.data ?? []).reduce((sum, day) => sum + day.count, 0)
  const countries = geography.data ?? []
  const totalVisitors = countries.reduce((sum, row) => sum + row.unique_ips, 0)
  const africanVisitors = countries.filter(row => isAfrican(row.country_code)).reduce((sum, row) => sum + row.unique_ips, 0)
  const africaShare = totalVisitors ? Math.round((africanVisitors / totalVisitors) * 100) : 0

  const leadCategory = [...(stats?.categories ?? [])].sort((a, b) => b.count - a.count)[0]
  const categoryTotal = (stats?.categories ?? []).reduce((sum, item) => sum + item.count, 0)
  const topCountry = countries[0] && countryLabel(countries[0].country_code)
  const waiting = status('PENDING')
  const roles = (stats?.roles ?? []).map(item => ({ ...item, ...(ROLES[item.role] ?? { label: item.role, color: C.muted }) }))
  const rolesTotal = roles.reduce((sum, item) => sum + item.count, 0)
  const ranked = ranking === 'viewed' ? stats?.topViewedDepots : stats?.topDownloadedDepots

  const today = new Date().toLocaleDateString('fr-FR', { day: 'numeric', month: 'long', year: 'numeric' })

  return (
    <div>
      <AdminPageHeader
        title="Tableau de bord"
        description={`La plateforme au ${today}`}
        photo="dakar"
        action={<Segmented id="dashboard-period" tone="dark" options={Object.keys(PERIODS) as Period[]} value={period} onChange={setPeriod} />}
      />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <Kpi label="Mémoires publiés" value={status('PUBLISHED')} icon={<Journal />} loading={dashboard.isLoading} series={creations.data?.trend}
          hint={`${stats?.totalDepots ?? 0} dépôts au total`} />
        <Kpi label="Membres" value={stats?.totalUsers ?? 0} icon={<Group />} loading={dashboard.isLoading} series={registrations.data?.trend}
          hint={overview.data ? `${overview.data.newSignups7d} nouveaux sur 7 jours` : '—'} />
        <Kpi label="Téléchargements" value={downloadTotal} icon={<Download />} loading={downloads.isLoading} series={downloads.data}
          hint={`sur ${period}, dont ${overview.data?.downloads24h ?? 0} aujourd'hui`} />
        <Kpi label="Comptes vérifiés" value={Math.round(stats?.verificationRate ?? 0)} suffix=" %" icon={<ShieldCheck />} loading={dashboard.isLoading} meter={Math.round(stats?.verificationRate ?? 0)}
          hint={`${stats?.verifiedUsers ?? 0} sur ${stats?.totalUsers ?? 0} membres`} />
      </div>

      <section className="mt-3 rounded-2xl bg-card p-5 sm:p-6">
        <h2 className="mb-4 font-sans text-[1.02rem] font-semibold tracking-normal">À retenir</h2>
        <ul className="grid gap-x-8 gap-y-4 md:grid-cols-2 xl:grid-cols-4">
          <Insight icon={<Journal />}>
            {leadCategory ? <><strong>{leadCategory.name}</strong> réunit {categoryTotal ? Math.round((leadCategory.count / categoryTotal) * 100) : 0} % des mémoires.</> : 'Les domaines se dessinent avec les premiers mémoires.'}
          </Insight>
          <Insight icon={<TrendingUp />}>
            <strong>{overview.data?.newSignups7d ?? 0} membres</strong> ont rejoint la plateforme cette semaine
            {overview.data && overview.data.newSignups7dDelta !== 0 && <>, soit {overview.data.newSignups7dDelta > 0 ? '+' : ''}{overview.data.newSignups7dDelta} % par rapport à la semaine d'avant</>}.
          </Insight>
          <Insight icon={<Globe />}>
            {topCountry ? <><strong>{africaShare} %</strong> de l'audience vient d'Afrique, {topCountry.name} en tête.</> : "L'origine des lecteurs apparaîtra avec les premières visites."}
          </Insight>
          <Insight icon={<Lightbulb />}>
            {waiting > 0 ? <><strong>{waiting} mémoire{waiting > 1 ? 's' : ''}</strong> attend{waiting > 1 ? 'ent' : ''} une vérification. <Link to="/admin/depots" className="font-medium text-accent hover:underline">Ouvrir</Link></> : 'Aucun mémoire n’attend de relecture.'}
          </Insight>
        </ul>
      </section>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1.7fr_1fr]">
        <Panel title="Croissance de la communauté" description={`Cumul sur ${period}`}>
          {registrations.isLoading || creations.isLoading ? <ChartSkeleton height={280} /> : growth.length ? (
            <>
              <div className="mb-2 flex gap-5 text-sm">
                <span className="flex items-center gap-2"><span className="size-2.5 rounded-full bg-ink" /> Membres</span>
                <span className="flex items-center gap-2"><span className="size-2.5 rounded-full bg-accent" /> Mémoires déposés</span>
              </div>
              <ResponsiveContainer width="100%" height={260}>
                <AreaChart data={growth} margin={{ left: -12, right: 4, top: 8 }}>
                  <defs>
                    <linearGradient id="g-members" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor={C.ink} stopOpacity={0.16} /><stop offset="100%" stopColor={C.ink} stopOpacity={0} /></linearGradient>
                    <linearGradient id="g-theses" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor={C.accent} stopOpacity={0.24} /><stop offset="100%" stopColor={C.accent} stopOpacity={0} /></linearGradient>
                  </defs>
                  <CartesianGrid vertical={false} stroke={C.grid} />
                  <XAxis dataKey="date" tickFormatter={fmtDay} tick={axisTick} tickLine={false} axisLine={false} minTickGap={32} />
                  <YAxis tick={axisTick} tickLine={false} axisLine={false} width={44} />
                  <Tooltip contentStyle={tooltipStyle} labelFormatter={value => fmtDay(String(value))} cursor={{ stroke: C.grid }} />
                  <Area type="monotone" dataKey="members" name="Membres" stroke={C.ink} strokeWidth={2.5} fill="url(#g-members)" />
                  <Area type="monotone" dataKey="theses" name="Mémoires déposés" stroke={C.accent} strokeWidth={2.5} fill="url(#g-theses)" />
                </AreaChart>
              </ResponsiveContainer>
            </>
          ) : <EmptyState />}
        </Panel>

        <Panel title="Circuit de publication" description="Où en sont les mémoires">
          {dashboard.isLoading ? <ChartSkeleton height={160} /> : (
            <div className="flex h-full flex-col justify-between gap-5">
              <Split parts={Object.entries(STATUSES).map(([key, value]) => ({ key, ...value, count: status(key) }))} />
              {waiting > 0 && (
                <Link to="/admin/depots" className="group flex items-center justify-between rounded-xl bg-gold-soft px-4 py-3 text-sm font-medium text-gold-deep transition-colors hover:bg-accent hover:text-white">
                  {waiting} en attente de vérification
                  <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" />
                </Link>
              )}
            </div>
          )}
        </Panel>
      </div>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1.2fr_1fr]">
        <Panel title="Domaines de recherche" description="Mémoires par domaine">
          {dashboard.isLoading ? <ChartSkeleton height={200} /> : stats?.categories.length ? (
            <Ranked
              rows={[...stats.categories].sort((a, b) => b.count - a.count).slice(0, 6).map(item => ({
                id: String(item.category_id),
                label: item.name,
                value: item.count,
                display: `${item.count} · ${categoryTotal ? Math.round((item.count / categoryTotal) * 100) : 0} %`,
              }))}
            />
          ) : <EmptyState />}
        </Panel>

        <Panel title="Communauté" description="Qui compose la plateforme">
          {dashboard.isLoading ? <ChartSkeleton height={200} /> : rolesTotal ? (
            <div className="flex h-full flex-col items-center justify-center gap-5 sm:flex-row">
              <div className="relative size-44 shrink-0">
                <ResponsiveContainer width="100%" height="100%">
                  <PieChart>
                    <Pie data={roles} dataKey="count" nameKey="label" innerRadius={58} outerRadius={84} paddingAngle={3} stroke="none" cornerRadius={6}>
                      {roles.map(item => <Cell key={item.role} fill={item.color} />)}
                    </Pie>
                    <Tooltip contentStyle={tooltipStyle} />
                  </PieChart>
                </ResponsiveContainer>
                <div className="pointer-events-none absolute inset-0 grid place-items-center text-center">
                  <div>
                    <p className="text-3xl leading-none font-semibold tracking-tight">{number(rolesTotal)}</p>
                    <p className="mt-1 text-xs text-muted-foreground">comptes</p>
                  </div>
                </div>
              </div>
              <ul className="w-full space-y-3">
                {roles.map(item => (
                  <li key={item.role} className="flex items-center gap-2.5 text-sm">
                    <span className="size-2.5 rounded-full" style={{ background: item.color }} />
                    <span className="flex-1 text-muted-foreground">{item.label}</span>
                    <span className="font-semibold tabular-nums">{item.count}</span>
                  </li>
                ))}
              </ul>
            </div>
          ) : <EmptyState />}
        </Panel>
      </div>

      <div className="mt-3 grid gap-3 lg:grid-cols-[1.2fr_1fr]">
        <Panel title="Les mémoires qui comptent" extra={<AdminTabs id="dashboard-ranking" value={ranking} onChange={setRanking} tabs={[{ key: 'viewed', label: 'Consultés' }, { key: 'downloaded', label: 'Téléchargés' }]} className="-my-2" />}>
          {dashboard.isLoading ? <ChartSkeleton height={200} /> : ranked?.length ? (
            <Ranked
              rows={ranked.slice(0, 6).map(depot => ({
                id: String(depot.depot_id),
                label: <Link to={`/depots/${depot.depot_id}`} className="transition-colors hover:text-accent">{depot.title}</Link>,
                hint: depot.category,
                value: ranking === 'viewed' ? depot.view_count : depot.download_count,
              }))}
            />
          ) : <EmptyState />}
        </Panel>

        <Panel title="Rayonnement" description={`D'où viennent les visiteurs, ${period}`} extra={<Link to="/admin/audience" className="text-sm font-medium text-accent hover:underline">Audience</Link>}>
          {geography.isLoading ? <ChartSkeleton height={200} /> : countries.length ? (
            <div className="space-y-5">
              <div>
                <div className="flex h-3 overflow-hidden rounded-full bg-secondary">
                  <m.div className="h-full origin-left bg-accent" style={{ width: `${africaShare}%` }} initial={{ scaleX: 0 }} animate={{ scaleX: 1 }} transition={{ duration: 1, ease: EASE }} />
                </div>
                <p className="mt-2 text-sm text-muted-foreground"><strong className="text-foreground">{africaShare} %</strong> des visiteurs sont en Afrique, {100 - africaShare} % ailleurs</p>
              </div>
              <Ranked
                tone="ink"
                rows={countries.slice(0, 5).map(row => {
                  const { flag, name } = countryLabel(row.country_code)
                  return { id: row.country_code, label: <span className={cn('inline-flex items-center gap-2')}><span aria-hidden>{flag}</span>{name}</span>, value: row.unique_ips, display: `${row.unique_ips} · ${totalVisitors ? Math.round((row.unique_ips / totalVisitors) * 100) : 0} %` }
                })}
              />
            </div>
          ) : <EmptyState />}
        </Panel>
      </div>
    </div>
  )
}
