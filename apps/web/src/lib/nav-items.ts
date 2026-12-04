import type { SidebarItem } from '@squamed/ui';

// The shell's module list, kept out of the layout so the login page can pick a landing route from the
// same source: a nurse should not land on a dashboard their role cannot read.
export const navItems: SidebarItem[] = [
  { id: 'dashboard', label: 'Dashboard', href: '/dashboard' },
  { id: 'patients', label: 'Patients', href: '/patients' },
  { id: 'ward', label: 'Ward', href: '/ward' },
  { id: 'nursing', label: 'Nursing', href: '/nursing' },
  { id: 'empi', label: 'EMPI Review', href: '/empi' },
  { id: 'tasks', label: 'Task Inbox', href: '/tasks' },
  { id: 'audit', label: 'Audit Viewer', href: '/audit' },
  { id: 'appointments', label: 'Appointments', href: '/appointments' },
  { id: 'reception', label: 'Reception & Triage', href: '/reception' },
  { id: 'queue', label: 'Queue', href: '/queue' },
  { id: 'emergency', label: 'Emergency', href: '/emergency' },
  { id: 'downtime', label: 'Downtime Pack', href: '/downtime' },
  { id: 'consult', label: 'Consultation', href: '/consult' },
  { id: 'orders', label: 'Orders', href: '/orders' },
  { id: 'laboratory', label: 'Laboratory', href: '/laboratory' },
  { id: 'radiology', label: 'Radiology', href: '/radiology' },
  { id: 'pharmacy', label: 'Pharmacy', href: '/pharmacy' },
  { id: 'billing', label: 'Billing', href: '/billing' },
  { id: 'communication', label: 'Communication', href: '/communication' },
  { id: 'workflow', label: 'Workflow', href: '/workflow' },
  { id: 'integrations', label: 'Integrations', href: '/integrations' },
  { id: 'developer', label: 'Developer', href: '/developer' },
  { id: 'marketplace', label: 'Marketplace', href: '/marketplace' },
  { id: 'ai', label: 'AI Assistant', href: '/ai' },
  { id: 'scribe', label: 'AI Scribe', href: '/scribe' },
  { id: 'master-data', label: 'Master Data', href: '/master-data' },
  { id: 'hospital-config', label: 'Hospital Config', href: '/hospital-config' },
  { id: 'settings', label: 'Settings', href: '/settings' },
];
