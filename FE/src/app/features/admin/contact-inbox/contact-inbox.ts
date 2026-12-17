import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { environment } from '../../../../environments/environment';
import { PageResult } from '../../../core/models/page-result';
import { Pagination } from '../../../shared/components/pagination/pagination';

interface ContactMessage {
  id: string;
  name: string;
  email: string;
  subject: string;
  message: string;
  createdAt: string;
}

@Component({
  selector: 'app-contact-inbox',
  imports: [CommonModule, Pagination],
  template: `
    <h2 class="mb-4">Tin nhắn liên hệ</h2>
    <p *ngIf="loading" role="status">Đang tải tin nhắn…</p>
    <div *ngIf="error" class="alert alert-warning" role="alert">
      Không thể tải tin nhắn. <button type="button" class="btn btn-link" (click)="load(page)">Tải lại</button>
    </div>
    <p *ngIf="!loading && !error && !rows.length" class="text-muted">Chưa có tin nhắn liên hệ.</p>
    <details *ngFor="let row of rows" class="card p-3 mb-2">
      <summary><strong>{{ row.subject }}</strong> · {{ row.name }} · {{ row.createdAt | date:'dd/MM/yyyy HH:mm' }}</summary>
      <p class="mt-3 mb-2"><a [href]="'mailto:' + row.email">{{ row.email }}</a></p>
      <p class="mb-0" style="white-space: pre-wrap; overflow-wrap: anywhere">{{ row.message }}</p>
    </details>
    <app-pagination *ngIf="total > 10" [page]="page" [size]="10" [total]="total" [loading]="loading"
      [showSize]="false" (pageChange)="load($event)"></app-pagination>
  `,
})
export class ContactInbox {
  private readonly http = inject(HttpClient);
  rows: ContactMessage[] = [];
  page = 0;
  total = 0;
  loading = false;
  error = false;

  ngOnInit(): void { this.load(0); }

  load(page: number): void {
    this.loading = true;
    this.error = false;
    this.http.get<PageResult<ContactMessage>>(`${environment.apiUrl}/contact-messages`, { params: { page } })
      .subscribe({
        next: result => {
          this.rows = result.content;
          this.page = result.number;
          this.total = result.totalElements;
          this.loading = false;
        },
        error: () => {
          this.error = true;
          this.loading = false;
        },
      });
  }
}
