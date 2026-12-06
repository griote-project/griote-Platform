import { TableSkeleton } from "@/components/skeletons/ContentSkeletons"
import { useState } from 'react';
import {
  getAllAnnouncementsForAdmin, createAnnouncement, updateAnnouncement,
  deleteAnnouncement, publishAnnouncement, archiveAnnouncement, scheduleAnnouncement, unscheduleAnnouncement,
} from '../../../services/announcement.service';
import type { Announcement } from '../../../types/announcement';
import type { AnnouncementFormData } from './types';
import { ScheduleDialog } from '@/components/admin/ScheduleDialog';
import { apiMessage } from '@/lib/errors';
import { formatSchedule } from '@/lib/schedule';
import {
  Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle,
} from '../../../components/ui/dialog';
import { Plus, Calendar, Megaphone } from "@/components/icons";
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { toast } from 'sonner';
import AnnouncementsTable from './AnnouncementsTable';
import AnnouncementForm from './AnnouncementForm';
import { stateOf, type AnnouncementState } from './state';
import {
  AdminPageHeader, AdminStatsCard, AdminTabs, GoldButton, SearchInput,
} from '@/components/admin';

const successMessages = {
  keep: 'Annonce enregistrée', review: 'Annonce enregistrée', now: 'Annonce publiée', schedule: 'Publication programmée',
};

/** Saves the text first, then applies the publication choice; returns what failed of the second step. */
async function saveThenPublish(save: () => Promise<Announcement>, { mode, at }: AnnouncementFormData['publication']) {
  const saved = await save();
  try {
    if (mode === 'now') await publishAnnouncement(saved.announcement_id);
    if (mode === 'schedule' && at) await scheduleAnnouncement(saved.announcement_id, at);
    if (mode === 'keep' && saved.scheduled_at) await unscheduleAnnouncement(saved.announcement_id);
    return null;
  } catch (error) {
    return apiMessage(error, 'réessayez depuis la liste.');
  }
}

function report(failure: string | null, { mode }: AnnouncementFormData['publication']) {
  if (failure) toast.error(`Annonce enregistrée, mais pas la publication : ${failure}`);
  else toast.success(successMessages[mode]);
}

export default function AdminAnnouncements() {
  const [search, setSearch]           = useState('');
  const [statusFilter, setStatusFilter] = useState<'all' | AnnouncementState>('all');
  const [openCreate, setOpenCreate]   = useState(false);
  const [openEdit, setOpenEdit]       = useState(false);
  const [selected, setSelected]       = useState<Announcement | null>(null);
  const [planTarget, setPlanTarget]   = useState<Announcement | null>(null);

  const qc = useQueryClient();

  const { data, isLoading } = useQuery<Announcement[]>({
    queryKey: ['announcements'],
    queryFn: getAllAnnouncementsForAdmin,
  });

  const invalidate = () => qc.invalidateQueries({ queryKey: ['announcements'] });

  const createMut = useMutation({
    mutationFn: (data: AnnouncementFormData) => saveThenPublish(() => createAnnouncement(data), data.publication),
    onSuccess: (failure, data) => { report(failure, data.publication); invalidate(); setOpenCreate(false); },
    onError: (error) => toast.error(apiMessage(error, 'Erreur lors de la création')),
  });

  const updateMut = useMutation({
    mutationFn: ({ id, ...data }: { id: number } & AnnouncementFormData) =>
      saveThenPublish(() => updateAnnouncement(id, data), data.publication),
    onSuccess: (failure, data) => { report(failure, data.publication); invalidate(); setOpenEdit(false); },
    onError: (error) => toast.error(apiMessage(error, 'Erreur lors de la mise à jour')),
  });

  const scheduleMut = useMutation({
    mutationFn: ({ id, at }: { id: number; at: string | null }) =>
      at ? scheduleAnnouncement(id, at) : unscheduleAnnouncement(id),
    onSuccess: (_, { at }) => {
      invalidate();
      toast.success(at ? `Publication programmée ${formatSchedule(at)}` : 'Programmation annulée');
      setPlanTarget(null);
    },
    onError: (error) => toast.error(apiMessage(error, 'Impossible de modifier la programmation')),
  });

  const publishMut = useMutation({ mutationFn: publishAnnouncement,  onSuccess: invalidate });
  const archiveMut = useMutation({ mutationFn: archiveAnnouncement,  onSuccess: invalidate });
  const deleteMut  = useMutation({
    mutationFn: deleteAnnouncement,
    onSuccess: () => { toast.success('Annonce supprimée'); invalidate(); },
  });

  const announcements = (data ?? []).filter(a =>
    (statusFilter === 'all' || stateOf(a) === statusFilter) &&
    (!search || a.title.toLowerCase().includes(search.toLowerCase()))
  );

  const count = (s: string) => (data ?? []).filter(a => stateOf(a) === s).length;

  return (
    <div>
      <AdminPageHeader
        title="Annonces"
        photo="discussion"
        description="Communiqués et informations à destination des utilisateurs"
        action={
          <GoldButton icon={<Plus className="h-4 w-4" />} onClick={() => setOpenCreate(true)}>Nouvelle annonce</GoldButton>
        }
      />

      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        <AdminStatsCard title="Publiées" value={count('PUBLISHED')} icon={<Megaphone />} onClick={() => setStatusFilter('PUBLISHED')} active={statusFilter === 'PUBLISHED'} />
        <AdminStatsCard title="Programmées" value={count('SCHEDULED')} icon={<Calendar />} onClick={() => setStatusFilter('SCHEDULED')} active={statusFilter === 'SCHEDULED'} />
        <AdminStatsCard title="Brouillons" value={count('DRAFT')} icon={<Megaphone />} onClick={() => setStatusFilter('DRAFT')} active={statusFilter === 'DRAFT'} />
        <AdminStatsCard title="Archivées" value={count('ARCHIVED')} icon={<Megaphone />} onClick={() => setStatusFilter('ARCHIVED')} active={statusFilter === 'ARCHIVED'} />
      </div>

      <div className="mt-3 overflow-hidden rounded-2xl bg-card">
        <div className="flex flex-col gap-2 border-b border-border px-2 sm:px-4 lg:flex-row lg:items-center lg:justify-between">
          <AdminTabs
            id="announcements"
            value={statusFilter}
            onChange={key => setStatusFilter(key as 'all' | AnnouncementState)}
            tabs={[
              { key: 'all', label: 'Toutes', count: (data ?? []).length },
              { key: 'PUBLISHED', label: 'Publiées', count: count('PUBLISHED') },
              { key: 'SCHEDULED', label: 'Programmées', count: count('SCHEDULED') },
              { key: 'DRAFT', label: 'Brouillons', count: count('DRAFT') },
              { key: 'ARCHIVED', label: 'Archivées', count: count('ARCHIVED') },
            ]}
          />
          <div className="px-2 pb-3 lg:w-80 lg:p-0">
            <SearchInput value={search} onChange={setSearch} placeholder="Rechercher une annonce" />
          </div>
        </div>

        {/* Content */}
        <div className="px-5 py-2">
          {isLoading ? (
            <TableSkeleton rows={5} columns={3} />
          ) : (
            <AnnouncementsTable
              data={announcements}
              isLoading={isLoading}
              onPublish={id => publishMut.mutate(id)}
              onArchive={id => archiveMut.mutate(id)}
              onDelete={id => deleteMut.mutate(id)}
              onEdit={a => { setSelected(a); setOpenEdit(true); }}
              onSchedule={setPlanTarget}
            />
          )}
        </div>
      </div>

      {planTarget && (
        <ScheduleDialog
          title={planTarget.title}
          current={planTarget.scheduled_at}
          pending={scheduleMut.isPending}
          onClose={() => setPlanTarget(null)}
          onSchedule={at => scheduleMut.mutate({ id: planTarget.announcement_id, at })}
          onUnschedule={() => scheduleMut.mutate({ id: planTarget.announcement_id, at: null })}
        />
      )}

      {/* Create dialog */}
      <Dialog open={openCreate} onOpenChange={setOpenCreate}>
        <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>Nouvelle annonce</DialogTitle>
            <DialogDescription>Rédigez et configurez votre annonce.</DialogDescription>
          </DialogHeader>
          <AnnouncementForm loading={createMut.isPending} onSubmit={createMut.mutate} onCancel={() => setOpenCreate(false)} />
        </DialogContent>
      </Dialog>

      {/* Edit dialog */}
      <Dialog open={openEdit} onOpenChange={setOpenEdit}>
        <DialogContent className="max-w-4xl max-h-[90vh] overflow-y-auto">
          <DialogHeader>
            <DialogTitle>Modifier l'annonce</DialogTitle>
            <DialogDescription>Mettez à jour le contenu et les paramètres.</DialogDescription>
          </DialogHeader>
          {selected && (
            <AnnouncementForm
              initialValues={{
                title: selected.title,
                content: selected.content,
                cover_image_url: selected.cover_image_url,
                is_featured: selected.is_featured,
                status: selected.status,
                scheduled_at: selected.scheduled_at,
              }}
              loading={updateMut.isPending}
              onSubmit={data => updateMut.mutate({ id: selected.announcement_id, ...data })}
              onCancel={() => setOpenEdit(false)}
            />
          )}
        </DialogContent>
      </Dialog>
    </div>
  );
}
