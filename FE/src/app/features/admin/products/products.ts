import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms'; 
import { ProductService } from '../../../core/services/product';
import { BranchService, Branch } from '../../../core/services/branch.service';
import { ToastrService } from 'ngx-toastr';
import { ProductDetail } from '../../../shared/components/product-detail/product-detail';

interface InventoryProduct {
  branchId: string;
  productId: string;
  productName: string;
  imageUrl: string;
  quantity: number;
}

@Component({
  selector: 'app-admin-products',
  standalone: true,
  imports: [CommonModule, FormsModule, ProductDetail],
  templateUrl: './products.html',
  styleUrl: './products.scss',
})
export class AdminProducts implements OnInit {
  products: InventoryProduct[] = [];
  isLoading = true;
  page = 0;
  size = 10;
  totalPages = 1;
  totalElements = 0;
  branches: Branch[] = [];
  branchId: string = '';
  deleting = false;
  selectedProductId?: string;

  constructor(
    private productService: ProductService,
    private branchService: BranchService,
    private toastr: ToastrService,
  ) {}

  ngOnInit(): void {
    this.branchService.getBranches().subscribe({
      next: (data) => {
        this.branches = data;
        if (this.branches.length > 0) {
          this.branchId = this.branches[0].id;
          this.loadProducts();
        } else {
          this.isLoading = false;
        }
      },
      error: () => {
        this.isLoading = false;
      }
    });
  }

  loadProducts(): void {
    if (!this.branchId) {
      this.products = [];
      this.totalPages = 1;
      this.totalElements = 0;
      this.isLoading = false;
      return;
    }
    this.isLoading = true;
    const body = {
      page: this.page,
      size: this.size,
      sortBy: 'lastUpdatedAt',
      sortDir: 'DESC',
      branchId: this.branchId
    };
    this.productService.searchInventoryByBranch(body).subscribe({
      next: res => {
        if (body.branchId !== this.branchId || body.page !== this.page) return;
        if (this.page > 0 && this.page >= res.result.totalPages) {
          this.page = Math.max(0, res.result.totalPages - 1);
          this.loadProducts();
          return;
        }
        this.products = res.result.content;
        this.totalPages = res.result.totalPages;
        this.totalElements = res.result.totalElements;
        this.isLoading = false;
      },
      error: () => {
        if (body.branchId !== this.branchId || body.page !== this.page) return;
        this.isLoading = false;
        this.products = [];
        this.totalPages = 1;
        this.totalElements = 0;
      }
    });
  }

  onBranchChange() {
    this.page = 0;
    this.loadProducts();
  }

  onPageChange(page: number) {
    if (page >= 0 && page < this.totalPages) {
      this.page = page;
      this.loadProducts();
    }
  }

  deleteProduct(productId: string): void {
    if (this.deleting || !confirm('Xóa sản phẩm đã hết hàng khỏi kho của chi nhánh này?')) return;
    this.deleting = true;
    this.productService.removeEmptyStock(this.branchId, productId).subscribe({
      next: () => {
        this.deleting = false;
        this.toastr.success('Đã xóa sản phẩm khỏi kho chi nhánh.');
        this.loadProducts();
      },
      error: err => {
        this.deleting = false;
        this.toastr.error(err.status === 409 ? 'Chỉ có thể xóa sản phẩm khi tồn kho bằng 0.' : 'Không thể xóa sản phẩm khỏi kho.');
        this.loadProducts();
      },
    });
  }
}
