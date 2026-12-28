import { render, screen } from '@testing-library/react';
import '@testing-library/jest-dom/vitest';
import { describe, expect, it } from 'vitest';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from './Table';
import { Tooltip } from './Tooltip';

describe('Table accessibility', () => {
  it('adds scope to header cells and aria-sort to sortable headers', () => {
    render(
      <Table caption="Admissions" aria-label="Admissions table">
        <TableHeader>
          <TableRow>
            <TableHead>Bed</TableHead>
            <TableHead sortable sortDirection="asc">Patient</TableHead>
          </TableRow>
        </TableHeader>
        <TableBody>
          <TableRow>
            <TableCell>A-101</TableCell>
            <TableCell>Jane Doe</TableCell>
          </TableRow>
        </TableBody>
      </Table>,
    );
    expect(screen.getByRole('table', { name: 'Admissions table' })).toBeInTheDocument();
    expect(screen.getByText('Admissions')).toBeInTheDocument();
    const headers = screen.getAllByRole('columnheader');
    expect(headers[0]).toHaveAttribute('scope', 'col');
    expect(headers[1]).toHaveAttribute('scope', 'col');
    expect(headers[0]).not.toHaveAttribute('aria-sort');
    expect(headers[1]).toHaveAttribute('aria-sort', 'ascending');
  });

  it('marks body rows for hover transition styling', () => {
    render(
      <Table>
        <TableBody>
          <TableRow>
            <TableCell>Row</TableCell>
          </TableRow>
        </TableBody>
      </Table>,
    );
    expect(screen.getByRole('row')).toHaveClass('sq-table-row');
  });

  it('allows a row scope override', () => {
    render(
      <table>
        <tbody>
          <tr>
            <TableHead scope="row">Label</TableHead>
          </tr>
        </tbody>
      </table>,
    );
    expect(screen.getByRole('rowheader')).toHaveAttribute('scope', 'row');
  });
});

describe('Tooltip accessibility', () => {
  it('links the trigger to the tooltip with aria-describedby and keeps existing ids', () => {
    render(
      <Tooltip label="Adult maximum 4g">
        <button type="button" aria-describedby="existing-help">Dose</button>
      </Tooltip>,
    );
    const trigger = screen.getByRole('button', { name: 'Dose' });
    const describedBy = trigger.getAttribute('aria-describedby');
    expect(describedBy).toContain('existing-help');
    expect(describedBy?.split(' ')).toHaveLength(2);
  });
});
