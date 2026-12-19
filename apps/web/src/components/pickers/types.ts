export type ApiFetch = <T>(path: string, options?: RequestInit) => Promise<T>;

export interface PickerOption {
  id: string;
  label: string;
  subtitle?: string | null;
}

export interface BasePickerProps {
  apiFetch: ApiFetch;
  value: PickerOption | null;
  onChange: (option: PickerOption | null) => void;
  label?: string;
  placeholder?: string;
  disabled?: boolean;
  allowClear?: boolean;
}
