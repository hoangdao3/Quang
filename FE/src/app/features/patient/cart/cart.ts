import { Component, OnInit, AfterViewInit } from '@angular/core';
import { CartService, CartItem } from '../../../core/services/cartService';
import { ToastrService } from 'ngx-toastr';
import { CommonModule } from '@angular/common'; 
import { FormsModule } from '@angular/forms';
import { CheckoutDialog } from '../../../shared/components/checkout-dialog/checkout-dialog';
import * as AOS from 'aos';
import { RouterModule } from '@angular/router';
import { Pagination } from '../../../shared/components/pagination/pagination';
import { boundPage } from '../../../core/models/page-result';
@Component({
  selector: 'app-cart',
  standalone: true, 
  templateUrl: './cart.html',
  imports: [
    RouterModule,
    CommonModule,
    FormsModule,
    CheckoutDialog, Pagination
  ],
  styleUrls: ['./cart.scss'],
})
export class CartComponent implements OnInit {
  cartItems: CartItem[] = [];
  page = 0; size = 5;
  get visibleItems() { return this.cartItems.slice(this.page * this.size, (this.page + 1) * this.size); }
  showCheckoutDialog = false;

  constructor(
    private cartService: CartService,
    private toastr: ToastrService
  ) {}

  ngOnInit(): void {
    AOS.init({ once: true });
    this.cartService.cart$.subscribe(items => {
      this.cartItems = items;
      this.page = boundPage(this.page, items.length, this.size);
    });
  }

  ngAfterViewInit() {
  AOS.refresh();
  }

  updateQuantity(itemId: number | string, quantity: number): void {
    const newQuantity = Math.floor(quantity);
    if (newQuantity < 1) {
      this.removeItem(itemId);
      return;
    }
    this.cartService.updateQuantity(itemId, newQuantity);
    this.toastr.info('Đã cập nhật số lượng');
  }

  removeItem(itemId: number | string): void {
    this.cartService.removeFromCart(itemId);
    this.toastr.success('Đã xóa sản phẩm khỏi giỏ hàng');
  }

  getTotal(): number {
    return this.cartService.getTotalPrice();
  }

  openCheckoutDialog(): void {
    if (this.cartItems.length === 0) {
      this.toastr.warning('Giỏ hàng trống');
      return;
    }
    this.showCheckoutDialog = true;
  }

  closeCheckoutDialog(): void {
    this.showCheckoutDialog = false;
  }
}
