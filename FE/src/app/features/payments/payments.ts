import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription, interval } from 'rxjs';
import { BankTransferService, Receipt, paymentStatusLabel, paymentPurposeLabel } from '../../core/services/bank-transfer.service';
import { AuthService } from '../../core/services/auth';
import { Pagination } from '../../shared/components/pagination/pagination';

@Component({
  selector: 'app-payments', standalone: true, imports: [CommonModule, FormsModule, RouterLink, Pagination],
  template: `
    <main class="payment-page" [class.embedded]="manage">
      <div class="topbar"><a [routerLink]="home">← Về ứng dụng</a><button class="btn btn-outline-primary" (click)="load()" [disabled]="loading">Làm mới</button></div>
      <section class="payment-card">
        <p class="eyebrow">{{ manage ? 'QUẢN LÝ CHUYỂN KHOẢN' : 'LỊCH SỬ GIAO DỊCH' }}</p>
        <h1>{{ manage ? 'Xác nhận thanh toán' : 'Thanh toán của tôi' }}</h1>
        <p *ngIf="manage">Đối chiếu mã chuyển khoản và số tiền của chi nhánh trước khi bấm “Đã nhận tiền”.</p>
        <label *ngIf="!manage" class="form-label" for="payment-status">Trạng thái</label>
        <select *ngIf="!manage" id="payment-status" class="form-select mb-3" [(ngModel)]="status" (change)="page = 0; load()"><option value="">Tất cả</option><option value="PENDING">Chưa thanh toán</option><option value="AWAITING_CONFIRMATION">Đang chờ xác nhận</option><option value="PAID">Đã thanh toán</option></select>
        <div *ngIf="error" class="alert alert-danger" role="alert">{{ error }}</div>
        <p *ngIf="loading" role="status">Đang tải…</p>
        <p *ngIf="!loading && !rows.length && !error" class="empty">Chưa có giao dịch ở trạng thái này.</p>
        <div class="table-responsive" *ngIf="rows.length"><table class="table align-middle"><thead><tr><th>Giao dịch</th><th>Số tiền</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
          <tbody><tr *ngFor="let row of rows"><td><strong>{{ row.transferContent }}</strong><br><small>{{ purposeLabel(row.purpose) }} · {{ row.createdAt | date:'dd/MM/yyyy HH:mm' }}</small></td><td>{{ row.amount | number:'1.0-0' }} đ</td><td><span class="status" [class.paid]="row.status === 'PAID'" [class.waiting]="row.status === 'AWAITING_CONFIRMATION'">{{ statusLabel(row.status) }}</span></td><td><a *ngIf="!manage" class="btn btn-sm btn-outline-primary me-2" [routerLink]="['/payments', row.id]">Chi tiết</a><button *ngIf="manage && row.status === 'AWAITING_CONFIRMATION'" class="btn btn-sm btn-success" [disabled]="!!confirming" (click)="confirm(row)">{{ confirming === row.id ? 'Đang xác nhận…' : 'Đã nhận tiền' }}</button></td></tr></tbody></table></div>
        <app-pagination [page]="page" [size]="size" [total]="totalElements" [loading]="loading || !!confirming" (pageChange)="page = $event; load()" (sizeChange)="size = $event; page = 0; load()"></app-pagination>
      </section>
    </main>`,
  styleUrl: './payments.scss'
})
export class Payments implements OnInit, OnDestroy {
  private api = inject(BankTransferService);
  private route = inject(ActivatedRoute);
  private auth = inject(AuthService);
  private subs = new Subscription();
  private request?: Subscription;
  manage = this.route.snapshot.data['manage'] === true;
  rows: Receipt[] = []; page = 0; size = 20; totalPages = 0; totalElements = 0;
  status = this.manage ? 'AWAITING_CONFIRMATION' : ''; loading = false; confirming = ''; error = '';
  statusLabel = paymentStatusLabel; purposeLabel = paymentPurposeLabel;
  get home() { return this.auth.isAdmin() ? '/admin' : this.auth.isStaff() ? '/staff' : this.auth.isDoctor() ? '/doctor' : '/home'; }
  ngOnInit() {
    const billId = this.route.snapshot.queryParamMap.get('billId');
    if (billId && !this.manage) {
      this.subs.add(this.api.bill(billId).subscribe({ next: () => this.load(), error: e => this.error = e.error?.message || 'Đơn hàng đã lưu nhưng chưa mở được thanh toán. Vui lòng liên hệ phòng khám.' }));
    } else this.load();
    this.subs.add(interval(5000).subscribe(() => { if (!this.loading && !this.confirming) this.load(true); }));
  }
  ngOnDestroy() { this.subs.unsubscribe(); this.request?.unsubscribe(); }
  load(silent = false) {
    this.request?.unsubscribe();
    if (!silent) { this.loading = true; this.error = ''; }
    this.request = this.api.list(this.manage, this.status, this.page, this.size).subscribe({next: result => {
      this.rows = result.content; this.totalPages = result.totalPages; this.totalElements = result.totalElements;
      if (!this.rows.length && this.page > 0) { this.page = Math.max(0, this.totalPages - 1); this.load(silent); return; }
      this.loading = false; this.error = '';
    }, error: e => { this.rows = []; this.totalElements = 0; this.loading = false; this.error = e.error?.message || 'Không tải được danh sách thanh toán.'; }});
  }
  confirm(row: Receipt) {
    if (this.confirming || !window.confirm(`Đã nhận đủ ${row.amount.toLocaleString('vi-VN')} đ cho ${row.transferContent}?`)) return;
    this.confirming = row.id; this.error = '';
    this.subs.add(this.api.confirm(row.id).subscribe({next: () => { this.confirming = ''; this.load(); }, error: e => { this.confirming = ''; this.error = e.error?.message || e.error?.detail || 'Không xác nhận được. Hãy kiểm tra tồn kho và thử lại.'; }}));
  }
}
