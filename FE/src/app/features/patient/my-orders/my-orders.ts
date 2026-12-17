import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { BehaviorSubject, catchError, map, of, startWith, switchMap } from 'rxjs';
import { BillService } from '../../../core/services/billService';
import { paymentStatusLabel } from '../../../core/services/bank-transfer.service';
import { Pagination } from '../../../shared/components/pagination/pagination';

@Component({
  standalone: true,
  imports: [CommonModule, Pagination],
  template: `
    <section class="container py-4">
      <h1 class="h3 mb-4">Đơn hàng của tôi</h1>
      @if (orders$ | async; as state) {
        @if (state.loading) { <p role="status">Đang tải đơn hàng…</p> }
        @else if (state.error) {
          <p role="alert">Không tải được đơn hàng. <button class="btn btn-link" (click)="load(page, size)">Thử lại</button></p>
        } @else if (state.result; as result) {
          @if (result.totalElements) {
            <div class="table-responsive"><table class="table align-middle">
              <thead><tr><th>Mã đơn</th><th>Ngày đặt</th><th>Người nhận</th><th>Tổng tiền</th><th>Thanh toán</th></tr></thead>
              <tbody>@for (order of result.content; track order.id) {
                <tr><td [title]="order.id">{{ order.id.slice(0, 8) }}</td>
                  <td>{{ order.createdAt | date:'dd/MM/yyyy HH:mm' }}</td><td>{{ order.recipientName }}</td>
                  <td>{{ order.totalAmount | number:'1.0-0' }} đ</td><td>{{ statusLabel(order.status) }}</td></tr>
              }</tbody>
            </table></div>
            <app-pagination [page]="page" [size]="size" [total]="result.totalElements"
              (pageChange)="load($event, size)" (sizeChange)="load(0, $event)" />
          } @else { <p>Bạn chưa có đơn hàng.</p> }
        }
      }
    </section>`
})
export class MyOrders {
  private bills = inject(BillService);
  page = 0;
  size = 10;
  private query = new BehaviorSubject({ page: this.page, size: this.size });
  readonly orders$ = this.query.pipe(
    switchMap(({ page, size }) => this.bills.myOrders(page, size).pipe(
      map(result => ({ result, loading: false, error: false })),
      startWith({ result: null, loading: true, error: false }),
      catchError(() => of({ result: null, loading: false, error: true }))
    )),
    takeUntilDestroyed()
  );

  load(page: number, size: number) {
    this.page = page;
    this.size = size;
    this.query.next({ page, size });
  }

  statusLabel(status: string) {
    const other: Record<string, string> = {
      FAILED: 'Thanh toán thất bại', CANCELLED: 'Đã hủy', PAID_BUT_DEDUCT_FAILED: 'Đã thanh toán, chờ xử lý kho'
    };
    return other[status] ?? paymentStatusLabel(status);
  }
}
