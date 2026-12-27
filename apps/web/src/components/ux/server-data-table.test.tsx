import { describe, expect, it, vi } from 'vitest';
import { act } from 'react';
import { ServerDataTable, type ServerDataTableColumn } from './server-data-table';
import { clickButton, flush, mount, textIncludes, typeInto } from '@/test-support/react-dom-test';

interface Row {
  id: string;
  name: string;
  status: string;
}

const columns: ServerDataTableColumn<Row>[] = [
  { key: 'name', header: 'Name', sortable: true },
  { key: 'status', header: 'Status', sortable: true },
];

const rows: Row[] = [
  { id: '1', name: 'Asha', status: 'ACTIVE' },
  { id: '2', name: 'Bilal', status: 'INACTIVE' },
  { id: '3', name: 'Chen', status: 'ACTIVE' },
];

describe('ServerDataTable', () => {
  it('searches, sorts and paginates rows', async () => {
    const mounted = mount(
      <ServerDataTable columns={columns} rows={rows} getRowId={(r) => r.id} tableCode="patients" defaultPageSize={2} />,
    );
    await flush();
    expect(textIncludes(mounted.container, 'Asha')).toBe(true);
    expect(textIncludes(mounted.container, 'Chen')).toBe(false);

    await clickButton(mounted.container, 'Next');
    await flush();
    expect(textIncludes(mounted.container, 'Chen')).toBe(true);

    await typeInto(mounted.container, 'Search table', 'bilal');
    await flush();
    expect(textIncludes(mounted.container, 'Bilal')).toBe(true);
    expect(textIncludes(mounted.container, 'Asha')).toBe(false);
    mounted.unmount();
  });

  it('selects rows, runs bulk actions, exports CSV and handles keyboard navigation', async () => {
    const onBulk = vi.fn();
    const onExport = vi.fn();
    const onActivate = vi.fn();
    const mounted = mount(
      <ServerDataTable
        columns={columns}
        rows={rows}
        getRowId={(r) => r.id}
        tableCode="patients"
        bulkActions={[{ code: 'archive', label: 'Archive selected', onRun: onBulk }]}
        onExportCsv={onExport}
        onRowActivate={onActivate}
        savedViews={[{ id: 'v1', name: 'Active', columnsJson: '["name"]' }]}
      />,
    );
    await flush();

    const grid = mounted.container.querySelector('[role="grid"]') as HTMLElement;
    await act(async () => {
      grid.dispatchEvent(new KeyboardEvent('keydown', { key: 'ArrowDown', bubbles: true }));
    });
    await act(async () => {
      grid.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', bubbles: true }));
    });
    expect(onActivate).toHaveBeenCalledWith(rows[0]);

    const rowCheckbox = mounted.container.querySelector('input[aria-label="Select row 2"]') as HTMLInputElement;
    await act(async () => {
      rowCheckbox.click();
    });
    expect(textIncludes(mounted.container, '1 selected')).toBe(true);
    await clickButton(mounted.container, 'Archive selected');
    expect(onBulk).toHaveBeenCalledWith(['2']);

    await clickButton(mounted.container, 'Export CSV');
    expect(onExport).toHaveBeenCalled();
    const csv = onExport.mock.calls[0][0] as string;
    expect(csv.split('\n')[0]).toBe('Name,Status');

    await clickButton(mounted.container, 'Density: comfortable');
    expect(textIncludes(mounted.container, 'Density: compact')).toBe(true);
    mounted.unmount();
  });

  it('shows loading, error and empty states', async () => {
    const loading = mount(<ServerDataTable columns={columns} rows={rows} getRowId={(r) => r.id} loading />);
    await flush();
    expect(textIncludes(loading.container, 'Loading...')).toBe(true);
    loading.unmount();

    const errored = mount(<ServerDataTable columns={columns} rows={rows} getRowId={(r) => r.id} error="Boom" />);
    await flush();
    expect(textIncludes(errored.container, 'Boom')).toBe(true);
    errored.unmount();

    const empty = mount(<ServerDataTable columns={columns} rows={[]} getRowId={(r) => r.id} emptyText="Nothing here" />);
    await flush();
    expect(textIncludes(empty.container, 'Nothing here')).toBe(true);
    empty.unmount();
  });
});
