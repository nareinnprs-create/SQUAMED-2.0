'use client';

import { useEffect, useState } from 'react';
import { ContentPanel, Stack, PageHeader, Badge, StatusIndicator, Table, TableHeader, TableBody, TableRow, TableHead, TableCell, Button, Input, Modal,
  t,
} from '@squamed/ui';
import { useAuth } from '@squamed/auth';

const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL ?? 'http://localhost:8080/api/v1';

interface Hospital {
  id: string;
  name: string;
  code: string;
  country: string;
  city: string;
  timezone: string;
  currency: string;
  status: string;
}

interface Department {
  id: string;
  name: string;
  code: string;
  type: string;
  status: string;
}

interface Room {
  id: string;
  name: string;
  code: string | null;
  type: string;
  maxBeds: number;
  tariffPerDay: number | null;
}

export default function HospitalConfigPage() {
  const { accessToken } = useAuth();
  const [hospitals, setHospitals] = useState<Hospital[]>([]);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [rooms, setRooms] = useState<Room[]>([]);
  const [tariffs, setTariffs] = useState<Record<string, string>>({});
  const [roomModal, setRoomModal] = useState(false);
  const [newRoom, setNewRoom] = useState({ name: '', code: '', type: 'general', maxBeds: '1', tariffPerDay: '0' });
  const [selectedHospital, setSelectedHospital] = useState<Hospital | null>(null);
  const [hospitalModal, setHospitalModal] = useState(false);
  const [deptModal, setDeptModal] = useState(false);
  const [newHospital, setNewHospital] = useState({ name: '', code: '', country: 'India', city: '', timezone: 'Asia/Kolkata', currency: 'INR' });
  const [newDept, setNewDept] = useState({ name: '', code: '', type: 'outpatient' });
  const [error, setError] = useState<string | null>(null);

  async function authorizedFetch(path: string, options: RequestInit = {}) {
    const response = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers: {
        'Content-Type': 'application/json',
        ...(accessToken ? { Authorization: `Bearer ${accessToken}` } : {}),
        ...options.headers,
      },
    });
    if (!response.ok) {
      const body = await response.json().catch(() => null);
      throw new Error(body?.error?.message ?? `Request failed (${response.status})`);
    }
    const json = await response.json();
    return json.data;
  }

  async function loadHospitals() {
    try {
      const data = await authorizedFetch('/hospital-config/hospitals');
      setHospitals(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load hospitals');
    }
  }

  async function openHospital(hospital: Hospital) {
    setSelectedHospital(hospital);
    try {
      const data = await authorizedFetch(`/hospital-config/hospitals/${hospital.id}/departments`);
      setDepartments(data ?? []);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load departments');
    }
    try {
      const data = await authorizedFetch(`/hospital-config/hospitals/${hospital.id}/rooms`);
      setRooms(data ?? []);
      setTariffs(Object.fromEntries((data ?? []).map((r: Room) => [r.id, String(r.tariffPerDay ?? 0)])));
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load rooms');
    }
  }

  // India: room rent is billed per class, so the tariff lives on the room master.
  async function saveTariff(room: Room, tariffPerDay: string) {
    if (!selectedHospital) return;
    setError(null);
    try {
      await authorizedFetch(`/hospital-config/hospitals/${selectedHospital.id}/rooms/${room.id}`, {
        method: 'PUT',
        body: JSON.stringify({ tariffPerDay: Number(tariffPerDay) }),
      });
      await openHospital(selectedHospital);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to save tariff');
    }
  }

  async function createRoom() {
    if (!selectedHospital) return;
    setError(null);
    try {
      await authorizedFetch(`/hospital-config/hospitals/${selectedHospital.id}/rooms`, {
        method: 'POST',
        body: JSON.stringify({
          name: newRoom.name,
          code: newRoom.code,
          type: newRoom.type,
          maxBeds: Number(newRoom.maxBeds),
          tariffPerDay: Number(newRoom.tariffPerDay),
        }),
      });
      setRoomModal(false);
      setNewRoom({ name: '', code: '', type: 'general', maxBeds: '1', tariffPerDay: '0' });
      await openHospital(selectedHospital);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create room');
    }
  }

  async function createHospital() {
    setError(null);
    try {
      await authorizedFetch('/hospital-config/hospitals', {
        method: 'POST',
        body: JSON.stringify(newHospital),
      });
      setHospitalModal(false);
      setNewHospital({ name: '', code: '', country: 'India', city: '', timezone: 'Asia/Kolkata', currency: 'INR' });
      await loadHospitals();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create hospital');
    }
  }

  async function createDepartment() {
    if (!selectedHospital) return;
    setError(null);
    try {
      await authorizedFetch(`/hospital-config/hospitals/${selectedHospital.id}/departments`, {
        method: 'POST',
        body: JSON.stringify(newDept),
      });
      setDeptModal(false);
      setNewDept({ name: '', code: '', type: 'outpatient' });
      await openHospital(selectedHospital);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to create department');
    }
  }

  useEffect(() => {
    if (accessToken) void loadHospitals();
  }, [accessToken]);

  return (
    <div style={{ padding: 24 }}>
      <PageHeader
        title={t('Hospital Configuration')}
        description={t('Build and maintain hospital, campus, department and service hierarchies.')}
        actions={<Button size="sm" onClick={() => { setError(null); setHospitalModal(true); }}>{t('Add hospital')}</Button>}
      />

      {error ? <StatusIndicator tone="critical" label={error} /> : null}

      <Stack gap={16}>
        <ContentPanel>
          <Table>
            <TableHeader>
              <TableRow>
                <TableHead>{t('Code')}</TableHead>
                <TableHead>{t('Name')}</TableHead>
                <TableHead>{t('Country')}</TableHead>
                <TableHead>{t('City')}</TableHead>
                <TableHead>Timezone</TableHead>
                <TableHead>{t('Currency')}</TableHead>
                <TableHead>{t('Status')}</TableHead>
              </TableRow>
            </TableHeader>
            <TableBody>
              {hospitals.length === 0 ? (
                <TableRow>
                  <TableCell>No hospitals configured yet.</TableCell>
                </TableRow>
              ) : (
                hospitals.map((hospital) => (
                  <TableRow
                    key={hospital.id}
                    style={{ cursor: 'pointer', background: selectedHospital?.id === hospital.id ? 'var(--sq-primary-soft)' : undefined }}
                    onClick={() => void openHospital(hospital)}
                  >
                    <TableCell>{hospital.code}</TableCell>
                    <TableCell>{hospital.name}</TableCell>
                    <TableCell>{hospital.country}</TableCell>
                    <TableCell>{hospital.city}</TableCell>
                    <TableCell>{hospital.timezone}</TableCell>
                    <TableCell>{hospital.currency}</TableCell>
                    <TableCell>
                      <Badge variant={hospital.status === 'active' ? 'success' : 'neutral'}>{hospital.status}</Badge>
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </ContentPanel>

        {selectedHospital ? (
          <ContentPanel>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
              <strong>Rooms &amp; tariffs — {selectedHospital.name}</strong>
              <Button size="sm" onClick={() => { setError(null); setRoomModal(true); }}>{t('Add room')}</Button>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Class')}</TableHead>
                  <TableHead>{t('Beds')}</TableHead>
                  <TableHead>Tariff / day</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {rooms.length === 0 ? (
                  <TableRow>
                    <TableCell>No rooms yet.</TableCell>
                  </TableRow>
                ) : (
                  rooms.map((room) => (
                    <TableRow key={room.id}>
                      <TableCell>{room.code}</TableCell>
                      <TableCell>{room.name}</TableCell>
                      <TableCell>{room.type}</TableCell>
                      <TableCell>{room.maxBeds}</TableCell>
                      <TableCell>
                        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-end' }}>
                          <Input
                            label=""
                            value={tariffs[room.id] ?? ''}
                            onChange={(e) => setTariffs({ ...tariffs, [room.id]: e.target.value })}
                          />
                          <Button size="sm" variant="outline" onClick={() => void saveTariff(room, tariffs[room.id] ?? '0')}>
                            {t('Save')}
                          </Button>
                        </div>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}

        {selectedHospital ? (
          <ContentPanel>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
              <strong>Departments — {selectedHospital.name}</strong>
              <Button size="sm" onClick={() => { setError(null); setDeptModal(true); }}>{t('Add department')}</Button>
            </div>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>{t('Code')}</TableHead>
                  <TableHead>{t('Name')}</TableHead>
                  <TableHead>{t('Type')}</TableHead>
                  <TableHead>{t('Status')}</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {departments.length === 0 ? (
                  <TableRow>
                    <TableCell>No departments yet.</TableCell>
                  </TableRow>
                ) : (
                  departments.map((dept) => (
                    <TableRow key={dept.id}>
                      <TableCell>{dept.code}</TableCell>
                      <TableCell>{dept.name}</TableCell>
                      <TableCell>{dept.type}</TableCell>
                      <TableCell>
                        <Badge variant={dept.status === 'active' ? 'success' : 'neutral'}>{dept.status}</Badge>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </ContentPanel>
        ) : null}
      </Stack>

      <Modal
        open={hospitalModal}
        onClose={() => setHospitalModal(false)}
        title={t('Add hospital')}
        description="Register a hospital in the hierarchy."
        footer={
          <>
            <Button variant="outline" onClick={() => setHospitalModal(false)}>{t('Cancel')}</Button>
            <Button onClick={() => void createHospital()}>{t('Create')}</Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label={t('Name')} value={newHospital.name} onChange={(e) => setNewHospital({ ...newHospital, name: e.target.value })} />
          <Input label={t('Code')} value={newHospital.code} onChange={(e) => setNewHospital({ ...newHospital, code: e.target.value })} />
          <Input label={t('Country')} value={newHospital.country} onChange={(e) => setNewHospital({ ...newHospital, country: e.target.value })} />
          <Input label={t('City')} value={newHospital.city} onChange={(e) => setNewHospital({ ...newHospital, city: e.target.value })} />
          <Input label="Timezone" value={newHospital.timezone} onChange={(e) => setNewHospital({ ...newHospital, timezone: e.target.value })} />
          <Input label={t('Currency')} value={newHospital.currency} onChange={(e) => setNewHospital({ ...newHospital, currency: e.target.value })} />
        </Stack>
      </Modal>

      <Modal
        open={roomModal}
        onClose={() => setRoomModal(false)}
        title={t('Add room')}
        description="A room class with its per-day tariff."
        footer={
          <>
            <Button variant="outline" onClick={() => setRoomModal(false)}>{t('Cancel')}</Button>
            <Button onClick={() => void createRoom()}>{t('Create')}</Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label={t('Name')} value={newRoom.name} onChange={(e) => setNewRoom({ ...newRoom, name: e.target.value })} />
          <Input label={t('Code')} value={newRoom.code} onChange={(e) => setNewRoom({ ...newRoom, code: e.target.value })} />
          <Input label={t('Class')} value={newRoom.type} onChange={(e) => setNewRoom({ ...newRoom, type: e.target.value })} />
          <Input label={t('Beds')} value={newRoom.maxBeds} onChange={(e) => setNewRoom({ ...newRoom, maxBeds: e.target.value })} />
          <Input
            label="Tariff per day (INR)"
            value={newRoom.tariffPerDay}
            onChange={(e) => setNewRoom({ ...newRoom, tariffPerDay: e.target.value })}
          />
        </Stack>
      </Modal>

      <Modal
        open={deptModal}
        onClose={() => setDeptModal(false)}
        title={t('Add department')}
        description={`Department under ${selectedHospital?.name ?? ''}.`}
        footer={
          <>
            <Button variant="outline" onClick={() => setDeptModal(false)}>{t('Cancel')}</Button>
            <Button onClick={() => void createDepartment()}>{t('Create')}</Button>
          </>
        }
      >
        <Stack gap={12}>
          {error ? <StatusIndicator tone="critical" label={error} /> : null}
          <Input label={t('Name')} value={newDept.name} onChange={(e) => setNewDept({ ...newDept, name: e.target.value })} />
          <Input label={t('Code')} value={newDept.code} onChange={(e) => setNewDept({ ...newDept, code: e.target.value })} />
          <Input label={t('Type')} value={newDept.type} onChange={(e) => setNewDept({ ...newDept, type: e.target.value })} />
        </Stack>
      </Modal>
    </div>
  );
}