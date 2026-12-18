'use client';

import { useState } from 'react';
import { Button, Input, Modal, Select, StatusIndicator, Textarea, useI18n } from '@squamed/ui';
import { useApi } from '@/lib/use-api';
import { StaffPicker, type StaffOption } from '@/components/staff-picker';

const CHANNEL_TYPES = ['direct', 'group', 'department', 'hospital'];

interface NewChannelModalProps {
  open: boolean;
  onClose: () => void;
  onCreated: () => void;
}

export function NewChannelModal({ open, onClose, onCreated }: NewChannelModalProps) {
  const { t } = useI18n();
  const { apiFetch, isReady } = useApi();
  const [name, setName] = useState('');
  const [type, setType] = useState('group');
  const [description, setDescription] = useState('');
  const [members, setMembers] = useState<StaffOption[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [creating, setCreating] = useState(false);

  async function handleCreate() {
    if (!isReady || creating) return;
    setCreating(true);
    setError(null);
    try {
      await apiFetch('/communication/channels', {
        method: 'POST',
        body: JSON.stringify({
          name: name.trim(),
          type,
          description: description.trim() ? description.trim() : null,
          memberIds: members.map((member) => member.id),
        }),
      });
      setName('');
      setType('group');
      setDescription('');
      setMembers([]);
      onCreated();
      onClose();
    } catch (e) {
      setError(e instanceof Error ? e.message : t('Failed to create channel'));
    } finally {
      setCreating(false);
    }
  }

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={t('New channel')}
      description={t('Create a direct, group or department channel to start messaging.')}
      footer={
        <>
          <Button variant="outline" onClick={onClose}>
            {t('Cancel')}
          </Button>
          <Button
            loading={creating}
            disabled={!name.trim() || (type !== 'hospital' && members.length === 0)}
            onClick={() => void handleCreate()}
          >
            {t('Create channel')}
          </Button>
        </>
      }
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        {error ? <StatusIndicator tone="critical" label={error} /> : null}
        <Select label={t('Type')} value={type} onChange={(e) => setType(e.target.value)}>
          {CHANNEL_TYPES.map((channelType) => (
            <option key={channelType} value={channelType}>
              {channelType}
            </option>
          ))}
        </Select>
        <Input
          label={t('Name')}
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder="Cardiology Team"
          required
        />
        <Textarea
          label={t('Description')}
          rows={2}
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder={t('What is this channel for?')}
        />
        <StaffPicker
          apiFetch={apiFetch}
          endpoint="/communication/members"
          multiple
          label={type === 'hospital' ? t('Members (optional)') : t('Members')}
          placeholder={t('Search staff')}
          value={members}
          onChange={setMembers}
        />
        <span style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>
          {t('All users you add will receive a channel membership.')}
        </span>
      </div>
    </Modal>
  );
}
