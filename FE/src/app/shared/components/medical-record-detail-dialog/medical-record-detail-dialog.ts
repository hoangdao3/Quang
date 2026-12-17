import { Component, Input, Output, EventEmitter, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MedicalRecordDetail } from '../../../core/services/medical-record.service';
import { CartService } from '../../../core/services/cartService';
import { ToastrService } from 'ngx-toastr';
import { ProductService } from '../../../core/services/product';
import { firstValueFrom } from 'rxjs';
import { BankTransferService } from '../../../core/services/bank-transfer.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-medical-record-detail-dialog',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './medical-record-detail-dialog.html',
  styleUrls: ['./medical-record-detail-dialog.scss']
})
export class MedicalRecordDetailDialog {
  @Input() record: MedicalRecordDetail | null = null;
  @Input() open: boolean = false;
  @Input() ownRecord = false;
  @Output() close = new EventEmitter<void>();

  private cartService = inject(CartService);
  private toastr = inject(ToastrService);
  private productService = inject(ProductService);
  private transfers = inject(BankTransferService);
  private router = inject(Router);
  paymentBusy = false;

  pay(kind: 'service' | 'prescription') {
    if (!this.ownRecord || !this.record?.appointmentId || this.paymentBusy) return;
    this.paymentBusy = true;
    const request = kind === 'service' ? this.transfers.services(this.record.appointmentId) : this.transfers.prescription(this.record.appointmentId);
    request.subscribe({
      next: payment => { this.paymentBusy = false; this.onClose(); this.router.navigate(['/payments', payment.id]); },
      error: e => { this.paymentBusy = false; this.toastr.error(e.error?.message || 'Không mở được thanh toán.'); }
    });
  }

  onClose() {
    this.close.emit();
  }

  onBackdrop(event: MouseEvent) {
    this.onClose();
  }

  async addPrescriptionsToCart() {
    if (!this.record?.prescriptionItems?.length) return;

    // Lấy thông tin từng sản phẩm để lấy imageUrl
    const requests = this.record.prescriptionItems.map(item =>
      firstValueFrom(this.productService.getProductById(item.productId))
        .then(product => ({
          id: product.id,
          productName: product.productName,
          price: product.price ?? 0,
          description: product.description ?? '',
          stockQuantity: product.stockQuantity ?? 0,
          image: product.imageUrl ?? '',
          imageUrl: product.imageUrl ?? '',
          categoryName: product.categoryName ?? '',
          categoryId: product.categoryId ?? '',
          quantity: item.quantity
        }))
    );

    const products = await Promise.all(requests);

    for (const prod of products) {
      this.cartService.addToCart(prod, prod.quantity);
    }
    this.toastr.success('Đã thêm toàn bộ đơn thuốc vào giỏ hàng!');
  }
}
