import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { environment } from '../../../../environments/environment';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="dashboard">
      <h1 class="mb-4"><i class="bi bi-speedometer2"></i> Bảng điều khiển chi nhánh</h1>
      <p *ngIf="loading" role="status">Đang tải số liệu…</p>
      <div *ngIf="error" class="alert alert-warning" role="alert">
        {{ error }} <button type="button" class="btn btn-link" (click)="load()">Tải lại</button>
      </div>
      
      <div class="row g-3" *ngIf="stats as data">
        <div class="col-md-3">
          <div class="stat-card">
            <div class="stat-icon bg-primary">
              <i class="bi bi-file-medical"></i>
            </div>
            <div class="stat-content">
              <h3>{{ data.total }}</h3>
              <p>Tổng Bệnh Án</p>
            </div>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <div class="stat-icon bg-success">
              <i class="bi bi-check-circle"></i>
            </div>
            <div class="stat-content">
              <h3>{{ data.completed }}</h3>
              <p>Đã hoàn thành</p>
            </div>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <div class="stat-icon bg-warning">
              <i class="bi bi-clock-history"></i>
            </div>
            <div class="stat-content">
              <h3>{{ data.pending }}</h3>
              <p>Chưa hoàn thành</p>
            </div>
          </div>
        </div>

        <div class="col-md-3">
          <div class="stat-card">
            <div class="stat-icon bg-info">
              <i class="bi bi-graph-up"></i>
            </div>
            <div class="stat-content">
              <h3>{{ (data.total ? data.completed / data.total : 0) | percent:'1.0-1' }}</h3>
              <p>Tỷ lệ hoàn thành</p>
            </div>
          </div>
        </div>
      </div>

    </div>
  `,
  styles: [`
    .dashboard {
      h1 {
        color: #2c3e50;
        font-weight: 600;
      }
    }

    .stat-card {
      background: white;
      border-radius: 10px;
      padding: 1.5rem;
      box-shadow: 0 2px 8px rgba(0,0,0,0.1);
      display: flex;
      align-items: center;
      gap: 1rem;
      transition: transform 0.2s;

      &:hover {
        transform: translateY(-5px);
        box-shadow: 0 4px 12px rgba(0,0,0,0.15);
      }

      .stat-icon {
        width: 60px;
        height: 60px;
        border-radius: 10px;
        display: flex;
        align-items: center;
        justify-content: center;
        color: white;
        font-size: 1.75rem;
      }

      .stat-content {
        flex: 1;

        h3 {
          margin: 0;
          font-size: 2rem;
          font-weight: 700;
          color: #2c3e50;
        }

        p {
          margin: 0;
          color: #6c757d;
          font-size: 0.875rem;
        }
      }
    }
  `]
})
export class Dashboard {
  private readonly http = inject(HttpClient);
  stats?: { total: number; completed: number; pending: number };
  loading = false;
  error = '';

  ngOnInit(): void { this.load(); }

  load(): void {
    this.loading = true;
    this.error = '';
    this.http.get<NonNullable<Dashboard['stats']>>(`${environment.apiUrl}/medical-records/staff/dashboard`)
      .subscribe({
        next: stats => {
          this.stats = stats;
          this.loading = false;
        },
        error: err => {
          this.error = err.status === 403 ? 'Tài khoản chưa có quyền xem thống kê chi nhánh.' : 'Không thể tải số liệu.';
          this.loading = false;
        },
      });
  }
}
