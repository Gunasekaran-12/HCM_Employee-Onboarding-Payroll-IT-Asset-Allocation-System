import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { DataTable, Column } from '@/components/tables/DataTable';

interface TestItem {
  id: string;
  name: string;
  role: string;
}

const columns: Column<TestItem>[] = [
  { key: 'name', header: 'Name' },
  { key: 'role', header: 'Role' },
];

describe('DataTable component', () => {
  it('renders loading skeleton rows when isLoading is true', () => {
    const { container } = render(
      <DataTable<TestItem> columns={columns} data={[]} isLoading={true} />
    );
    expect(container.querySelectorAll('.animate-pulse').length).toBeGreaterThan(0);
  });

  it('renders empty state when data array is empty and not loading', () => {
    render(
      <DataTable<TestItem>
        columns={columns}
        data={[]}
        isLoading={false}
        emptyTitle="No records found"
        emptyDescription="Please adjust filters"
      />
    );
    expect(screen.getByText('No records found')).toBeInTheDocument();
    expect(screen.getByText('Please adjust filters')).toBeInTheDocument();
  });

  it('renders rows and cell content correctly', () => {
    const testData: TestItem[] = [
      { id: '1', name: 'John Doe', role: 'Software Engineer' },
      { id: '2', name: 'Jane Smith', role: 'Product Manager' },
    ];

    render(<DataTable<TestItem> columns={columns} data={testData} isLoading={false} />);

    expect(screen.getByText('John Doe')).toBeInTheDocument();
    expect(screen.getByText('Software Engineer')).toBeInTheDocument();
    expect(screen.getByText('Jane Smith')).toBeInTheDocument();
    expect(screen.getByText('Product Manager')).toBeInTheDocument();
  });

  it('renders error banner when error prop is provided', () => {
    render(
      <DataTable<TestItem>
        columns={columns}
        data={[]}
        error={{ status: 500, message: 'Server communication error' }}
      />
    );

    expect(screen.getByText('Failed to load data')).toBeInTheDocument();
    expect(screen.getByText('Server communication error')).toBeInTheDocument();
  });
});
