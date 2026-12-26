import { describe, expect, it } from 'vitest';
import { DeviceOpsWorkspace } from './workspace';
import { clickButton, fixtureApi, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

function fixtures(path: string, options?: RequestInit): unknown {
  const method = (options?.method ?? 'GET').toUpperCase();
  if (path === '/device-ops/devices' && method === 'GET') {
    return [
      {
        id: 'dev1',
        deviceCode: 'ICU-VENT-01',
        deviceName: 'ICU Ventilator 1',
        deviceType: 'VENTILATOR',
        location: 'ICU Bay 1',
        status: 'ONLINE',
        lastSeenAt: '2026-01-01T10:00:00Z',
      },
    ];
  }
  if (path === '/device-ops/devices' && method === 'POST') return { id: 'dev2' };
  if (path === '/device-ops/telemetry') return [];
  if (path === '/device-ops/alarms') {
    return [
      {
        id: 'alm1',
        deviceId: 'dev1',
        patientId: null,
        alarmCode: 'HIGH_AIRWAY_PRESSURE',
        severity: 'CRITICAL',
        message: 'Airway pressure above limit',
        status: 'ACTIVE',
        acknowledgedBy: null,
        acknowledgedAt: null,
      },
    ];
  }
  if (path === '/device-ops/commands') return [];
  if (path === '/device-ops/mappings') return [];
  if (path === '/device-ops/bedside') return [];
  if (path === '/device-ops/maintenance') return [];
  if (path === '/device-ops/summary') {
    return {
      totalDevices: 1,
      onlineDevices: 1,
      offlineDevices: 0,
      activeAlarms: 1,
      criticalAlarms: 1,
      queuedCommands: 0,
      activeMappings: 0,
      bedsideObservations: 0,
      pendingMaintenance: 0,
    };
  }
  return {};
}

describe('DeviceOpsWorkspace', () => {
  it('renders summary, devices and alarms', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DeviceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    expect(textIncludes(mounted.container, 'Total devices')).toBe(true);
    expect(textIncludes(mounted.container, 'Critical alarms')).toBe(true);
    expect(textIncludes(mounted.container, 'ICU-VENT-01')).toBe(true);
    await clickButton(mounted.container, 'Alarms');
    await flush();
    expect(textIncludes(mounted.container, 'HIGH_AIRWAY_PRESSURE')).toBe(true);
    mounted.unmount();
  });

  it('registers a device', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DeviceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();

    await typeInto(mounted.container, 'Device code', 'WARD-PUMP-02');
    await typeInto(mounted.container, 'Device name', 'Ward Infusion Pump 2');
    await typeInto(mounted.container, 'Device location', 'Ward B');
    await clickButton(mounted.container, 'Register device');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/device-ops/devices' && c.options?.method === 'POST');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toMatchObject({
      deviceCode: 'WARD-PUMP-02',
      deviceName: 'Ward Infusion Pump 2',
      deviceType: 'MONITOR',
      location: 'Ward B',
    });
    mounted.unmount();
  });

  it('acknowledges an alarm', async () => {
    const fixture = fixtureApi(fixtures);
    const mounted = mount(<DeviceOpsWorkspace apiFetch={fixture.apiFetch} />);
    await flush();
    await flush();
    await clickButton(mounted.container, 'Alarms');
    await flush();
    await clickButton(mounted.container, 'Acknowledge');
    await flush();

    const call = fixture.calls.find((c) => c.path === '/device-ops/alarms/alm1/status' && c.options?.method === 'PATCH');
    expect(call).toBeTruthy();
    expect(JSON.parse(String(call?.options?.body))).toEqual({ status: 'ACKNOWLEDGED' });
    mounted.unmount();
  });
});
