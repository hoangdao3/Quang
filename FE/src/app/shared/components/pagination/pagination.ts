import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

@Component({
  selector: 'app-pagination', standalone: true, imports: [CommonModule, FormsModule],
  template: `<nav class="pagination-bar" [class.compact]="compact" aria-label="Phân trang">
    <div class="page-info" aria-live="polite">{{ total ? 'Hiển thị ' + start + '–' + end + ' / ' + total : '0 kết quả' }}</div>
    <label *ngIf="showSize" class="size-label">Mỗi trang
      <select class="form-select form-select-sm" [ngModel]="size" (ngModelChange)="changeSize($event)" [disabled]="loading" aria-label="Số bản ghi mỗi trang"><option *ngFor="let option of sizes" [ngValue]="option">{{ option }}</option></select>
    </label>
    <div class="page-buttons">
      <button type="button" (click)="go(0)" [disabled]="loading || page <= 0" aria-label="Trang đầu" title="Trang đầu">«</button>
      <button type="button" (click)="go(page - 1)" [disabled]="loading || page <= 0" aria-label="Trang trước" title="Trang trước">‹</button>
      <ng-container *ngFor="let n of numbers"><span *ngIf="n === null" class="ellipsis">…</span><button type="button" *ngIf="n !== null" [class.current]="n === page" [attr.aria-current]="n === page ? 'page' : null" [disabled]="loading || n === page" (click)="go(n)">{{ n + 1 }}</button></ng-container>
      <button type="button" (click)="go(page + 1)" [disabled]="loading || page + 1 >= count" aria-label="Trang sau" title="Trang sau">›</button>
      <button type="button" (click)="go(count - 1)" [disabled]="loading || page + 1 >= count" aria-label="Trang cuối" title="Trang cuối">»</button>
    </div>
  </nav>`,
  styles: [`:host { display:block; } .pagination-bar { display:flex; flex-wrap:wrap; align-items:center; justify-content:space-between; gap:12px; padding:16px 0 4px; font-size:13px; color:#607086; } .page-info { white-space:nowrap; } .size-label { display:flex; align-items:center; gap:8px; white-space:nowrap; } select { width:72px; } .page-buttons { display:flex; align-items:center; gap:4px; } .page-buttons button { border:1px solid #d9e2ee; background:white; color:#355775; border-radius:7px; min-width:32px; height:32px; } .page-buttons button.current { background:#1764c0; color:white; border-color:#1764c0; } button:disabled { opacity:.4; cursor:default; } button.current:disabled { opacity:1; } button:not(:disabled):hover { background:#edf4fe; } .ellipsis { padding:0 4px; } .compact { justify-content:center; padding:10px; font-size:11px; gap:8px; } .compact .page-buttons button { min-width:26px; height:28px; } .compact .page-info { width:100%; text-align:center; } @media(max-width:480px) { .pagination-bar { justify-content:center; } .page-info { width:100%; text-align:center; } }`]
})
export class Pagination {
  @Input() page = 0;
  @Input() size = 10;
  @Input() total = 0;
  @Input() loading = false;
  @Input() compact = false;
  @Input() showSize = true;
  @Input() sizes = [5, 10, 20, 50];
  @Output() pageChange = new EventEmitter<number>();
  @Output() sizeChange = new EventEmitter<number>();
  get count() { return Math.max(1, Math.ceil(this.total / Math.max(1, this.size))); }
  get start() { return this.total ? this.page * this.size + 1 : 0; }
  get end() { return Math.min((this.page + 1) * this.size, this.total); }
  get numbers(): (number | null)[] {
    const selected = new Set([0, this.count - 1, this.page - 1, this.page, this.page + 1]);
    if (this.page <= 1) selected.add(2);
    if (this.page >= this.count - 2) selected.add(this.count - 3);
    const pages = [...selected].filter(p => p >= 0 && p < this.count).sort((a,b) => a-b);
    const result: (number | null)[] = [];
    for (const p of pages) { if (result.length && p - (result.at(-1) as number) > 1) result.push(null); result.push(p); }
    return result;
  }
  go(page: number) { if (!this.loading && Number.isInteger(page) && page >= 0 && page < this.count && page !== this.page) this.pageChange.emit(page); }
  changeSize(size: number) { if (!this.loading && this.sizes.includes(Number(size))) this.sizeChange.emit(Number(size)); }
}
