export interface PageResult<T> {
  content: T[];
  number: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export function boundPage(page: number, total: number, size: number): number {
  return Math.max(0, Math.min(page, Math.max(0, Math.ceil(total / Math.max(1, size)) - 1)));
}
