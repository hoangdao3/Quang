import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ServiceService, ServiceDto, ServiceSearchRequest } from '../../../core/services/service.service';
import { ServiceDetail } from '../../../shared/components/service-detail/service-detail';
import { Pagination } from '../../../shared/components/pagination/pagination';

@Component({
  selector: 'app-service-management',
  standalone: true,
  imports: [CommonModule, FormsModule, ServiceDetail, Pagination],
  templateUrl: './service-management.html',
  styleUrl: './service-management.scss',
})
export class ServiceManagement implements OnInit {
  services: ServiceDto[] = [];
  isLoading = false;

  // Quản lý phân trang và tìm kiếm
  searchTerm = '';
  page = 0;
  size = 10;
  totalElements = 0; totalPages = 0; private queryId = 0;

  // Quản lý trạng thái Popup
  showDetail = false;
  selectedServiceId?: string;
  // Khai báo mode để truyền vào Dialog
  currentMode: 'view' | 'edit' | 'add' = 'view';

  constructor(private serviceService: ServiceService) {}

  ngOnInit(): void {
    this.loadServices();
  }

  loadServices(): void {
    const query = ++this.queryId;
    this.isLoading = true;
    this.serviceService.searchPage({page: this.page, size: this.size, search: this.searchTerm.trim(), sortBy: 'serviceName', sortDir: 'asc'}).subscribe({
      next: result => {
        if (query !== this.queryId) return;
        this.services = result.content; this.totalElements = result.totalElements; this.totalPages = result.totalPages;
        if (!this.services.length && this.page > 0) { this.page = Math.max(0, this.totalPages - 1); this.loadServices(); return; }
        this.isLoading = false;
      },
      error: () => { if (query === this.queryId) { this.services = []; this.totalElements = 0; this.isLoading = false; } }
    });
  }

  onSearchChange(): void {
    this.page = 0;
    this.loadServices();
  }

  /**
   * Chế độ THÊM MỚI
   */
  addService(): void {
    this.selectedServiceId = undefined;
    this.currentMode = 'add';
    this.showDetail = true;
  }

  /**
   * Chế độ XEM CHI TIẾT (Chỉ đọc)
   */
  viewDetail(service: ServiceDto): void {
    this.selectedServiceId = service.id;
    this.currentMode = 'view';
    this.showDetail = true;
  }

  /**
   * Chế độ CHỈNH SỬA (Mở thẳng form sửa)
   */
  editService(service: ServiceDto): void {
    this.selectedServiceId = service.id;
    this.currentMode = 'edit';
    this.showDetail = true;
  }

  closeDetail(): void {
    this.showDetail = false;
    this.selectedServiceId = undefined;
  }

  onServiceUpdated(): void {
    this.loadServices();
  }

  deleteService(service: ServiceDto): void {
    if (confirm(`Bạn có chắc chắn muốn xóa dịch vụ "${service.serviceName}" không?`)) {
      this.serviceService.deleteService(service.id).subscribe({
        next: () => {
          alert('Xóa dịch vụ thành công!');
          this.loadServices();
        },
        error: (err) => {
          console.error('Lỗi khi xóa:', err);
          alert('Có lỗi xảy ra khi xóa dịch vụ.');
        }
      });
    }
  }

  nextPage(): void {
    if (this.page + 1 < this.totalPages) {
      this.page++;
      this.loadServices();
    }
  }

  prevPage(): void {
    if (this.page > 0) {
      this.page--;
      this.loadServices();
    }
  }
}
