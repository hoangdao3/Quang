import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Subscription, interval } from 'rxjs';
import { BankTransferService, TransferPayment, paymentStatusLabel, paymentPurposeLabel } from '../../core/services/bank-transfer.service';
import { AuthService } from '../../core/services/auth';

@Component({
  selector: 'app-payment-detail', standalone: true, imports: [CommonModule, RouterLink],
  template: `
    <main class="payment-page">
      <div class="topbar"><a routerLink="/payments">← Thanh toán của tôi</a><a [routerLink]="home">Về ứng dụng</a></div>
      <div *ngIf="error" class="alert alert-danger" role="alert">{{ error }} <button *ngIf="!payment" class="btn btn-link" (click)="load()">Thử lại</button></div>
      <p *ngIf="!payment && !error" role="status">Đang tải thông tin thanh toán…</p>
      <section *ngIf="payment as p" class="payment-card">
        <div class="heading"><div><p class="eyebrow">CHUYỂN KHOẢN NGÂN HÀNG</p><h1>{{ purposeLabel(p.purpose) }}</h1></div>
          <span class="status" [class.paid]="p.status === 'PAID'" [class.waiting]="p.status === 'AWAITING_CONFIRMATION'">{{ statusLabel(p.status) }}</span></div>
        <p class="amount">{{ p.amount | number:'1.0-0' }} <small>VNĐ</small></p>
        <div class="alert alert-info" *ngIf="p.bankDetails.demo">Thông tin ngân hàng và QR mẫu để minh họa. Vui lòng thay thông tin trước khi chuyển tiền thật.</div>
        <div class="transfer-info" *ngIf="p.status !== 'PAID'">
          <div class="qr"><img *ngIf="!qrError" [src]="p.bankDetails.qrImage" alt="Mã QR chuyển khoản" (error)="qrError = true"><p *ngIf="qrError">Không tải được ảnh QR. Bạn có thể chuyển khoản theo thông tin bên cạnh.</p></div>
          <dl><dt>Ngân hàng</dt><dd>{{ p.bankDetails.bank }}</dd><dt>Số tài khoản</dt><dd class="account">{{ p.bankDetails.stk }}</dd><dt>Nội dung chuyển khoản</dt><dd class="reference">{{ p.transferContent }}</dd><dt>Người thanh toán</dt><dd>{{ p.patientName }}</dd></dl>
        </div>
        <div *ngIf="p.status === 'PENDING'" class="action-box">
          <p>Sau khi chuyển khoản, bấm “Tôi đã thanh toán” để gửi yêu cầu xác nhận.</p>
          <button class="btn btn-primary btn-lg" [disabled]="busy" (click)="submit()">{{ busy ? 'Đang gửi…' : 'Tôi đã thanh toán' }}</button>
        </div>
        <div *ngIf="p.status === 'AWAITING_CONFIRMATION'" class="action-box waiting-box" role="status">
          <i class="bi bi-hourglass-split"></i><h2>Đang chờ xác nhận</h2><p>Đã ghi nhận thông báo chuyển khoản của bạn. Thanh toán sẽ hoàn tất khi nhân viên chi nhánh xác nhận đã nhận tiền.</p>
        </div>
        <div *ngIf="p.status === 'PAID'" class="action-box paid-box" role="status"><i class="bi bi-check-circle-fill"></i><h2>Đã thanh toán</h2><p>Phòng khám đã xác nhận nhận tiền lúc {{ p.paidAt | date:'HH:mm dd/MM/yyyy' }}.</p></div>
        <p class="footnote">Mã giao dịch: {{ p.transferContent }} · <button class="btn btn-link btn-sm" [disabled]="busy" (click)="load()">Cập nhật trạng thái</button></p>
      </section>
    </main>`,
  styleUrl: './payments.scss'
})
export class PaymentDetail implements OnInit, OnDestroy {
  private api = inject(BankTransferService);
  private route = inject(ActivatedRoute);
  private auth = inject(AuthService);
  private subs = new Subscription();
  payment: TransferPayment | null = null;
  error = ''; busy = false; qrError = false;
  statusLabel = paymentStatusLabel; purposeLabel = paymentPurposeLabel;
  get home() { return this.auth.isAdmin() ? '/admin' : this.auth.isStaff() ? '/staff' : this.auth.isDoctor() ? '/doctor' : '/home'; }
  ngOnInit() {
    this.subs.add(this.route.paramMap.subscribe(() => {
      this.payment = null;
      this.qrError = false;
      this.load();
    }));
    this.subs.add(interval(5000).subscribe(() => { if (this.payment?.status !== 'PAID' && !this.busy) this.load(true); }));
  }
  ngOnDestroy() { this.subs.unsubscribe(); }
  private accept(p: TransferPayment) {
    const rank = {PENDING: 0, AWAITING_CONFIRMATION: 1, PAID: 2};
    if (p.id !== this.route.snapshot.paramMap.get('id')) return;
    if (!this.payment || rank[p.status] >= rank[this.payment.status]) this.payment = p;
  }
  load(silent = false) {
    if (!silent) this.error = '';
    this.subs.add(this.api.get(this.route.snapshot.paramMap.get('id')!).subscribe({next: p => this.accept(p), error: e => { if (e.status === 403 || e.status === 401) this.payment = null; if (!silent || !this.payment) this.error = e.error?.message || e.error?.detail || 'Không tải được thanh toán. Vui lòng thử lại.'; }}));
  }
  submit() {
    if (!this.payment || this.busy) return;
    this.busy = true; this.error = '';
    this.subs.add(this.api.submit(this.payment.id).subscribe({next: p => { this.accept(p); this.busy = false; }, error: e => { this.busy = false; this.error = e.error?.message || e.error?.detail || 'Chưa gửi được thông báo. Vui lòng thử lại.'; }}));
  }
}
